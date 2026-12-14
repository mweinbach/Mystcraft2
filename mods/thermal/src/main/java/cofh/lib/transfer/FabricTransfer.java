package cofh.lib.transfer;

import cofh.lib.api.item.IEnergyContainerItem;
import cofh.lib.api.item.IFluidContainerItem;
import cofh.lib.fluid.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static cofh.lib.transfer.IFluidHandler.FluidAction.EXECUTE;
import static cofh.lib.transfer.IFluidHandler.FluidAction.SIMULATE;

/**
 * The boundary between CoFH's handler interfaces and the Fabric Transfer API / Team Reborn Energy.
 * <ul>
 * <li>{@link #register()} exposes every {@link IHandlerHost} block entity and every CoFH energy or fluid container
 * item to other mods.</li>
 * <li>{@code getItemHandler}, {@code getFluidHandler} and {@code getEnergyStorage} find a handler for any block or
 * item: CoFH's own directly, everything else through the Fabric lookups.</li>
 * </ul>
 * Items count one per item, fluids one millibucket per 81 droplets, energy one RF per Team Reborn Energy unit.
 */
public final class FabricTransfer {

    private FabricTransfer() {

    }

    /** Opens a transaction nested in the one already open, if any. */
    public static Transaction open() {

        TransactionContext current = Transaction.isOpen() ? Transaction.getCurrentUnsafe() : null;
        return current == null ? Transaction.openOuter() : Transaction.openNested(current);
    }

    private static boolean registered;

    public static void register() {

        if (registered) {
            return;
        }
        registered = true;
        ItemStorage.SIDED.registerFallback((world, pos, state, be, dir) -> be instanceof IHandlerHost host ? wrap(host.getItemHandler(dir)) : null);
        FluidStorage.SIDED.registerFallback((world, pos, state, be, dir) -> be instanceof IHandlerHost host ? wrap(host.getFluidHandler(dir)) : null);
        EnergyStorage.SIDED.registerFallback((world, pos, state, be, dir) -> be instanceof IHandlerHost host ? wrap(host.getEnergyStorage(dir)) : null);
    }

    /** Exposes CoFH energy and fluid container items; call once all items are registered. */
    public static void registerItems() {

        List<Item> energy = new ArrayList<>();
        List<Item> fluid = new ArrayList<>();
        for (Item item : Registry.ITEM) {
            if (item instanceof IEnergyContainerItem container && container.exposesEnergyStorage()) {
                energy.add(item);
            }
            if (item instanceof IFluidContainerItem container && container.exposesFluidHandler()) {
                fluid.add(item);
            }
        }
        if (!energy.isEmpty()) {
            EnergyStorage.ITEM.registerForItems((stack, ctx) -> new ItemContextEnergy(ctx), energy.toArray(Item[]::new));
        }
        if (!fluid.isEmpty()) {
            FluidStorage.ITEM.registerForItems((stack, ctx) -> new ItemContextFluid(ctx), fluid.toArray(Item[]::new));
        }
    }

    // region LOOKUPS
    @Nullable
    public static IItemHandler getItemHandler(@Nullable BlockEntity tile, @Nullable Direction side) {

        if (tile == null || tile.getLevel() == null) {
            return null;
        }
        if (tile instanceof IHandlerHost host) {
            return host.getItemHandler(side);
        }
        return getItemHandler(tile.getLevel(), tile.getBlockPos(), side);
    }

    @Nullable
    public static IItemHandler getItemHandler(Level level, BlockPos pos, @Nullable Direction side) {

        if (level.getBlockEntity(pos) instanceof IHandlerHost host) {
            return host.getItemHandler(side);
        }
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        return storage == null ? null : new StorageItemHandler(storage);
    }

    @Nullable
    public static IFluidHandler getFluidHandler(@Nullable BlockEntity tile, @Nullable Direction side) {

        if (tile == null || tile.getLevel() == null) {
            return null;
        }
        if (tile instanceof IHandlerHost host) {
            return host.getFluidHandler(side);
        }
        return getFluidHandler(tile.getLevel(), tile.getBlockPos(), side);
    }

    @Nullable
    public static IFluidHandler getFluidHandler(Level level, BlockPos pos, @Nullable Direction side) {

        if (level.getBlockEntity(pos) instanceof IHandlerHost host) {
            return host.getFluidHandler(side);
        }
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
        return storage == null ? null : new StorageFluidHandler(storage);
    }

    @Nullable
    public static IEnergyStorage getEnergyStorage(@Nullable BlockEntity tile, @Nullable Direction side) {

        if (tile == null || tile.getLevel() == null) {
            return null;
        }
        if (tile instanceof IHandlerHost host) {
            return host.getEnergyStorage(side);
        }
        return getEnergyStorage(tile.getLevel(), tile.getBlockPos(), side);
    }

    @Nullable
    public static IEnergyStorage getEnergyStorage(Level level, BlockPos pos, @Nullable Direction side) {

        if (level.getBlockEntity(pos) instanceof IHandlerHost host) {
            return host.getEnergyStorage(side);
        }
        EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, side);
        return storage == null ? null : new RebornEnergyHandler(storage);
    }

    /**
     * An energy handler for an item stack that changes the stack itself, as CoFH's code expects. CoFH items are used
     * directly; for other mods' items the result of each change is copied back onto the stack.
     */
    @Nullable
    public static IEnergyStorage getEnergyStorage(ItemStack stack) {

        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof IEnergyContainerItem item) {
            return item.exposesEnergyStorage() ? new cofh.lib.energy.EnergyContainerItemWrapper(stack, item) : null;
        }
        if (EnergyStorage.ITEM.find(stack, ContainerItemContext.withInitial(stack)) == null) {
            return null;
        }
        return new StackEnergyHandler(stack);
    }

    /** A fluid handler for an item stack. {@link IFluidHandlerItem#getContainer()} gives the resulting stack. */
    @Nullable
    public static IFluidHandlerItem getFluidHandler(ItemStack stack) {

        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof IFluidContainerItem item) {
            return item.exposesFluidHandler() ? new cofh.lib.fluid.FluidContainerItemWrapper(stack, item) : null;
        }
        if (FluidStorage.ITEM.find(stack, ContainerItemContext.withInitial(stack)) == null) {
            return null;
        }
        return new StackFluidHandler(stack);
    }

    /** Item stacks have no sides; the direction is ignored, as Forge's item capabilities ignored it. */
    @Nullable
    public static IEnergyStorage getEnergyStorage(ItemStack stack, @Nullable Direction side) {

        return getEnergyStorage(stack);
    }

    /** Item stacks have no sides; the direction is ignored, as Forge's item capabilities ignored it. */
    @Nullable
    public static IFluidHandlerItem getFluidHandler(ItemStack stack, @Nullable Direction side) {

        return getFluidHandler(stack);
    }

    /**
     * Empties the fluid container in a player's hand into a handler, like a bucket into a tank. Buckets and other
     * mods' containers are reached through Fabric's {@link FluidStorage#ITEM}; creative players keep their item.
     *
     * @return true if any fluid moved.
     */
    public static boolean emptyHeldContainer(IFluidHandler handler, Player player, InteractionHand hand) {

        Storage<FluidVariant> item = ContainerItemContext.forPlayerInteraction(player, hand).find(FluidStorage.ITEM);
        return item != null && moveFluid(item, wrap(handler), player, true);
    }

    /**
     * Fills the fluid container in a player's hand from a handler, like a bucket from a tank.
     *
     * @return true if any fluid moved.
     */
    public static boolean fillHeldContainer(IFluidHandler handler, Player player, InteractionHand hand) {

        Storage<FluidVariant> item = ContainerItemContext.forPlayerInteraction(player, hand).find(FluidStorage.ITEM);
        return item != null && moveFluid(wrap(handler), item, player, false);
    }

    private static boolean moveFluid(Storage<FluidVariant> from, Storage<FluidVariant> to, Player player, boolean emptying) {

        try (Transaction tx = Transaction.openOuter()) {
            FluidVariant moved = StorageUtil.findExtractableResource(from, tx);
            if (moved == null || StorageUtil.move(from, to, v -> true, Long.MAX_VALUE, tx) <= 0) {
                return false;
            }
            tx.commit();
            SoundEvent sound = emptying ? FluidVariantAttributes.getEmptySound(moved) : FluidVariantAttributes.getFillSound(moved);
            player.level.playSound(null, player.getX(), player.getY() + 0.5, player.getZ(), sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            return true;
        }
    }

    public static boolean hasEnergyStorage(ItemStack stack) {

        return getEnergyStorage(stack) != null;
    }

    public static boolean hasFluidHandler(ItemStack stack) {

        return getFluidHandler(stack) != null;
    }
    // endregion

    // region CoFH -> Fabric
    @Nullable
    public static Storage<ItemVariant> wrap(@Nullable IItemHandler handler) {

        return handler == null ? null : new ItemHandlerStorage(handler);
    }

    @Nullable
    public static Storage<FluidVariant> wrap(@Nullable IFluidHandler handler) {

        return handler == null ? null : new FluidHandlerStorage(handler);
    }

    @Nullable
    public static EnergyStorage wrap(@Nullable IEnergyStorage handler) {

        return handler == null ? null : new EnergyStorageAdapter(handler);
    }

    // region BLOCK ADAPTERS
    // CoFH handlers cannot roll back, so every mutation below is promised through HandlerJournal and executed only
    // when the outermost transaction commits.

    static class ItemHandlerStorage implements Storage<ItemVariant> {

        final IItemHandler handler;

        ItemHandlerStorage(IItemHandler handler) {

            this.handler = handler;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {

            long inserted = 0;
            for (int slot = 0; slot < handler.getSlots() && inserted < maxAmount; ++slot) {
                inserted += insertSlot(handler, slot, resource, maxAmount - inserted, tx);
            }
            return inserted;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {

            long extracted = 0;
            for (int slot = 0; slot < handler.getSlots() && extracted < maxAmount; ++slot) {
                extracted += extractSlot(handler, slot, resource, maxAmount - extracted, tx);
            }
            return extracted;
        }

        @Override
        public Iterator<StorageView<ItemVariant>> iterator() {

            List<StorageView<ItemVariant>> views = new ArrayList<>(handler.getSlots());
            for (int slot = 0; slot < handler.getSlots(); ++slot) {
                views.add(new SlotView(handler, slot));
            }
            return views.iterator();
        }

    }

    private record Promise(String direction, Object resource) {

    }

    static long insertSlot(IItemHandler handler, int slot, ItemVariant resource, long maxAmount, TransactionContext tx) {

        if (resource.isBlank() || maxAmount <= 0) {
            return 0;
        }
        HandlerJournal journal = HandlerJournal.of(handler, tx);
        Promise key = new Promise("insert", resource);
        long pending = journal.pending(slot, key);
        if (pending < 0) {
            return 0;
        }
        int total = (int) Math.min(Integer.MAX_VALUE, pending + maxAmount);
        ItemStack remainder = handler.insertItem(slot, resource.toStack(total), true);
        long accepted = Math.max(0, Math.min(maxAmount, total - remainder.getCount() - pending));
        journal.record(slot, key, accepted, () -> {
            long left = accepted;
            int max = Math.max(1, resource.getItem().getMaxStackSize());
            while (left > 0) {
                int attempt = (int) Math.min(max, left);
                int done = attempt - handler.insertItem(slot, resource.toStack(attempt), false).getCount();
                left -= done;
                if (done <= 0) {
                    break;
                }
            }
        });
        return accepted;
    }

    static long extractSlot(IItemHandler handler, int slot, ItemVariant resource, long maxAmount, TransactionContext tx) {

        ItemStack current = handler.getStackInSlot(slot);
        if (resource.isBlank() || maxAmount <= 0 || current.isEmpty() || !resource.matches(current)) {
            return 0;
        }
        HandlerJournal journal = HandlerJournal.of(handler, tx);
        Promise key = new Promise("extract", resource);
        long pending = journal.pending(slot, key);
        if (pending < 0) {
            return 0;
        }
        int total = (int) Math.min(Integer.MAX_VALUE, pending + maxAmount);
        ItemStack taken = handler.extractItem(slot, total, true);
        long accepted = resource.matches(taken) ? Math.max(0, Math.min(maxAmount, taken.getCount() - pending)) : 0;
        journal.record(slot, key, accepted, () -> {
            long left = accepted;
            while (left > 0) {
                ItemStack done = handler.extractItem(slot, (int) Math.min(Integer.MAX_VALUE, left), false);
                left -= done.getCount();
                if (done.isEmpty()) {
                    break;
                }
            }
        });
        return accepted;
    }

    static class SlotView implements SingleSlotStorage<ItemVariant> {

        final IItemHandler handler;
        final int slot;

        SlotView(IItemHandler handler, int slot) {

            this.handler = handler;
            this.slot = slot;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {

            return insertSlot(handler, slot, resource, maxAmount, tx);
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {

            return extractSlot(handler, slot, resource, maxAmount, tx);
        }

        @Override
        public boolean isResourceBlank() {

            return handler.getStackInSlot(slot).isEmpty();
        }

        @Override
        public ItemVariant getResource() {

            return ItemVariant.of(handler.getStackInSlot(slot));
        }

        @Override
        public long getAmount() {

            return handler.getStackInSlot(slot).getCount();
        }

        @Override
        public long getCapacity() {

            ItemStack stack = handler.getStackInSlot(slot);
            return stack.isEmpty() ? handler.getSlotLimit(slot) : Math.min(handler.getSlotLimit(slot), stack.getMaxStackSize());
        }

    }

    /** Fills or drains whole millibuckets; tanks share one promise group because handlers fill across tanks. */
    static long changeFluid(IFluidHandler handler, FluidVariant resource, long maxDroplets, boolean fill, TransactionContext tx) {

        int mb = FluidStack.fromDroplets(maxDroplets);
        if (mb <= 0 || resource.isBlank()) {
            return 0;
        }
        HandlerJournal journal = HandlerJournal.of(handler, tx);
        Promise key = new Promise(fill ? "fill" : "drain", resource);
        long pending = journal.pending(handler, key);
        if (pending < 0) {
            return 0;
        }
        int total = (int) Math.min(Integer.MAX_VALUE, pending + mb);
        int possible = fill ? handler.fill(new FluidStack(resource, total), SIMULATE)
                : handler.drain(new FluidStack(resource, total), SIMULATE).getAmount();
        int accepted = (int) Math.max(0, Math.min(mb, possible - pending));
        journal.record(handler, key, accepted, fill
                ? () -> handler.fill(new FluidStack(resource, accepted), EXECUTE)
                : () -> handler.drain(new FluidStack(resource, accepted), EXECUTE));
        return FluidStack.toDroplets(accepted);
    }

    static class FluidHandlerStorage implements Storage<FluidVariant> {

        final IFluidHandler handler;

        FluidHandlerStorage(IFluidHandler handler) {

            this.handler = handler;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext tx) {

            return changeFluid(handler, resource, maxAmount, true, tx);
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {

            return changeFluid(handler, resource, maxAmount, false, tx);
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {

            List<StorageView<FluidVariant>> views = new ArrayList<>(handler.getTanks());
            for (int tank = 0; tank < handler.getTanks(); ++tank) {
                views.add(new TankView(handler, tank));
            }
            return views.iterator();
        }

    }

    static class TankView implements StorageView<FluidVariant> {

        final IFluidHandler handler;
        final int tank;

        TankView(IFluidHandler handler, int tank) {

            this.handler = handler;
            this.tank = tank;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {

            FluidStack current = handler.getFluidInTank(tank);
            if (current.isEmpty() || !resource.isOf(current.getFluid()) || !resource.nbtMatches(current.getTag())) {
                return 0;
            }
            return changeFluid(handler, resource, Math.min(maxAmount, FluidStack.toDroplets(current.getAmount())), false, tx);
        }

        @Override
        public boolean isResourceBlank() {

            return handler.getFluidInTank(tank).isEmpty();
        }

        @Override
        public FluidVariant getResource() {

            return handler.getFluidInTank(tank).variant();
        }

        @Override
        public long getAmount() {

            return FluidStack.toDroplets(handler.getFluidInTank(tank).getAmount());
        }

        @Override
        public long getCapacity() {

            return FluidStack.toDroplets(handler.getTankCapacity(tank));
        }

    }

    static class EnergyStorageAdapter implements EnergyStorage {

        private static final Promise RECEIVE = new Promise("receive", "energy");
        private static final Promise EXTRACT = new Promise("extract", "energy");

        final IEnergyStorage handler;

        EnergyStorageAdapter(IEnergyStorage handler) {

            this.handler = handler;
        }

        private long change(long maxAmount, boolean receive, TransactionContext tx) {

            if (maxAmount <= 0) {
                return 0;
            }
            HandlerJournal journal = HandlerJournal.of(handler, tx);
            Promise key = receive ? RECEIVE : EXTRACT;
            long pending = journal.pending(handler, key);
            if (pending < 0) {
                return 0;
            }
            int total = (int) Math.min(Integer.MAX_VALUE, pending + maxAmount);
            int possible = receive ? handler.receiveEnergy(total, true) : handler.extractEnergy(total, true);
            int accepted = (int) Math.max(0, Math.min(maxAmount, possible - pending));
            journal.record(handler, key, accepted, receive
                    ? () -> handler.receiveEnergy(accepted, false)
                    : () -> handler.extractEnergy(accepted, false));
            return accepted;
        }

        @Override
        public boolean supportsInsertion() {

            return handler.canReceive();
        }

        @Override
        public long insert(long maxAmount, TransactionContext tx) {

            return change(maxAmount, true, tx);
        }

        @Override
        public boolean supportsExtraction() {

            return handler.canExtract();
        }

        @Override
        public long extract(long maxAmount, TransactionContext tx) {

            return change(maxAmount, false, tx);
        }

        @Override
        public long getAmount() {

            return handler.getEnergyStored();
        }

        @Override
        public long getCapacity() {

            return handler.getMaxEnergyStored();
        }

    }
    // endregion

    /** A CoFH energy item, seen through an item context: each change replaces the context's stack. */
    static class ItemContextEnergy implements EnergyStorage {

        final ContainerItemContext ctx;

        ItemContextEnergy(ContainerItemContext ctx) {

            this.ctx = ctx;
        }

        private ItemStack stack() {

            return ctx.getItemVariant().toStack((int) Math.max(1, Math.min(ctx.getAmount(), 64)));
        }

        private long change(long maxAmount, boolean insert, TransactionContext tx) {

            if (ctx.getAmount() != 1 || !(ctx.getItemVariant().getItem() instanceof IEnergyContainerItem item)) {
                return 0;
            }
            ItemStack stack = ctx.getItemVariant().toStack();
            int amount = (int) Math.min(Integer.MAX_VALUE, maxAmount);
            int done = insert ? item.receiveEnergy(stack, amount, false) : item.extractEnergy(stack, amount, false);
            if (done > 0 && ctx.exchange(ItemVariant.of(stack), 1, tx) != 1) {
                return 0;
            }
            return done;
        }

        @Override
        public long insert(long maxAmount, TransactionContext tx) {

            return change(maxAmount, true, tx);
        }

        @Override
        public long extract(long maxAmount, TransactionContext tx) {

            return change(maxAmount, false, tx);
        }

        @Override
        public long getAmount() {

            ItemStack stack = stack();
            return stack.getItem() instanceof IEnergyContainerItem item ? item.getEnergyStored(stack) : 0;
        }

        @Override
        public long getCapacity() {

            ItemStack stack = stack();
            return stack.getItem() instanceof IEnergyContainerItem item ? item.getMaxEnergyStored(stack) : 0;
        }

    }

    /** A CoFH fluid container item, seen through an item context: each change replaces the context's stack. */
    static class ItemContextFluid implements Storage<FluidVariant>, StorageView<FluidVariant> {

        final ContainerItemContext ctx;

        ItemContextFluid(ContainerItemContext ctx) {

            this.ctx = ctx;
        }

        private ItemStack stack() {

            return ctx.getItemVariant().toStack();
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext tx) {

            int mb = FluidStack.fromDroplets(maxAmount);
            if (mb <= 0 || ctx.getAmount() != 1 || !(ctx.getItemVariant().getItem() instanceof IFluidContainerItem item)) {
                return 0;
            }
            ItemStack stack = stack();
            int filled = item.fill(stack, new FluidStack(resource, mb), EXECUTE);
            if (filled > 0 && ctx.exchange(ItemVariant.of(stack), 1, tx) != 1) {
                return 0;
            }
            return FluidStack.toDroplets(filled);
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {

            int mb = FluidStack.fromDroplets(maxAmount);
            if (mb <= 0 || ctx.getAmount() != 1 || !(ctx.getItemVariant().getItem() instanceof IFluidContainerItem item)) {
                return 0;
            }
            ItemStack stack = stack();
            FluidStack current = item.getFluid(stack);
            if (current.isEmpty() || !resource.isOf(current.getFluid()) || !resource.nbtMatches(current.getTag())) {
                return 0;
            }
            int drained = item.drain(stack, mb, EXECUTE).getAmount();
            if (drained > 0 && ctx.exchange(ItemVariant.of(stack), 1, tx) != 1) {
                return 0;
            }
            return FluidStack.toDroplets(drained);
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {

            return List.<StorageView<FluidVariant>>of(this).iterator();
        }

        @Override
        public boolean isResourceBlank() {

            return getResource().isBlank();
        }

        @Override
        public FluidVariant getResource() {

            ItemStack stack = stack();
            return stack.getItem() instanceof IFluidContainerItem item ? item.getFluid(stack).variant() : FluidVariant.blank();
        }

        @Override
        public long getAmount() {

            ItemStack stack = stack();
            return stack.getItem() instanceof IFluidContainerItem item ? FluidStack.toDroplets(item.getFluidAmount(stack)) : 0;
        }

        @Override
        public long getCapacity() {

            ItemStack stack = stack();
            return stack.getItem() instanceof IFluidContainerItem item ? FluidStack.toDroplets(item.getCapacity(stack)) : 0;
        }

    }
    // endregion

    // region Fabric -> CoFH
    public static class StorageItemHandler implements IItemHandler {

        final Storage<ItemVariant> storage;

        public StorageItemHandler(Storage<ItemVariant> storage) {

            this.storage = storage;
        }

        /** The wrapped Fabric storage, so callers can tell whether two handlers reach the same inventory. */
        public Storage<ItemVariant> storage() {

            return storage;
        }

        private List<StorageView<ItemVariant>> views() {

            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (StorageView<ItemVariant> view : storage) {
                views.add(view);
            }
            return views;
        }

        @Override
        public int getSlots() {

            return Math.max(1, views().size());
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {

            List<StorageView<ItemVariant>> views = views();
            if (slot < 0 || slot >= views.size() || views.get(slot).isResourceBlank()) {
                return ItemStack.EMPTY;
            }
            StorageView<ItemVariant> view = views.get(slot);
            return view.getResource().toStack((int) Math.min(Integer.MAX_VALUE, view.getAmount()));
        }

        /** Fabric storages are not addressed by slot; this inserts wherever the storage accepts the stack. */
        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

            if (stack.isEmpty() || !storage.supportsInsertion()) {
                return stack;
            }
            long inserted;
            try (Transaction tx = open()) {
                inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), tx);
                if (!simulate) {
                    tx.commit();
                }
            }
            if (inserted <= 0) {
                return stack;
            }
            ItemStack remainder = stack.copy();
            remainder.shrink((int) inserted);
            return remainder;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {

            List<StorageView<ItemVariant>> views = views();
            if (amount <= 0 || slot < 0 || slot >= views.size() || views.get(slot).isResourceBlank()) {
                return ItemStack.EMPTY;
            }
            StorageView<ItemVariant> view = views.get(slot);
            ItemVariant resource = view.getResource();
            long extracted;
            try (Transaction tx = open()) {
                extracted = view.extract(resource, Math.min(amount, resource.getItem().getMaxStackSize()), tx);
                if (!simulate) {
                    tx.commit();
                }
            }
            return extracted <= 0 ? ItemStack.EMPTY : resource.toStack((int) extracted);
        }

        @Override
        public int getSlotLimit(int slot) {

            List<StorageView<ItemVariant>> views = views();
            return slot < 0 || slot >= views.size() ? 64 : (int) Math.min(Integer.MAX_VALUE, views.get(slot).getCapacity());
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

            if (stack.isEmpty() || !storage.supportsInsertion()) {
                return false;
            }
            try (Transaction tx = open()) {
                return storage.insert(ItemVariant.of(stack), 1, tx) > 0;
            }
        }

    }

    public static class StorageFluidHandler implements IFluidHandler {

        final Storage<FluidVariant> storage;

        public StorageFluidHandler(Storage<FluidVariant> storage) {

            this.storage = storage;
        }

        private List<StorageView<FluidVariant>> views() {

            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (StorageView<FluidVariant> view : storage) {
                views.add(view);
            }
            return views;
        }

        @Override
        public int getTanks() {

            return Math.max(1, views().size());
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {

            List<StorageView<FluidVariant>> views = views();
            if (tank < 0 || tank >= views.size() || views.get(tank).isResourceBlank()) {
                return FluidStack.EMPTY;
            }
            StorageView<FluidVariant> view = views.get(tank);
            return new FluidStack(view.getResource(), FluidStack.fromDroplets(view.getAmount()));
        }

        @Override
        public int getTankCapacity(int tank) {

            List<StorageView<FluidVariant>> views = views();
            return tank < 0 || tank >= views.size() ? 0 : FluidStack.fromDroplets(views.get(tank).getCapacity());
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {

            return !stack.isEmpty() && fill(new FluidStack(stack, 1), SIMULATE) > 0;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            if (resource.isEmpty() || !storage.supportsInsertion()) {
                return 0;
            }
            try (Transaction tx = open()) {
                long inserted = storage.insert(resource.variant(), FluidStack.toDroplets(resource.getAmount()), tx);
                int mb = FluidStack.fromDroplets(inserted);
                if (inserted != FluidStack.toDroplets(mb)) {
                    // Partial millibuckets cannot be represented; keep only whole ones.
                    tx.abort();
                    if (mb <= 0) {
                        return 0;
                    }
                    try (Transaction retry = open()) {
                        mb = FluidStack.fromDroplets(storage.insert(resource.variant(), FluidStack.toDroplets(mb), retry));
                        if (action.execute()) {
                            retry.commit();
                        }
                    }
                    return mb;
                }
                if (action.execute()) {
                    tx.commit();
                }
                return mb;
            }
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            if (resource.isEmpty() || !storage.supportsExtraction()) {
                return FluidStack.EMPTY;
            }
            try (Transaction tx = open()) {
                long extracted = storage.extract(resource.variant(), FluidStack.toDroplets(resource.getAmount()), tx);
                int mb = FluidStack.fromDroplets(extracted);
                if (extracted != FluidStack.toDroplets(mb)) {
                    tx.abort();
                    if (mb <= 0) {
                        return FluidStack.EMPTY;
                    }
                    try (Transaction retry = open()) {
                        mb = FluidStack.fromDroplets(storage.extract(resource.variant(), FluidStack.toDroplets(mb), retry));
                        if (action.execute()) {
                            retry.commit();
                        }
                    }
                    return mb <= 0 ? FluidStack.EMPTY : new FluidStack(resource, mb);
                }
                if (action.execute()) {
                    tx.commit();
                }
                return mb <= 0 ? FluidStack.EMPTY : new FluidStack(resource, mb);
            }
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            for (StorageView<FluidVariant> view : views()) {
                if (!view.isResourceBlank() && view.getAmount() > 0) {
                    return drain(new FluidStack(view.getResource(), maxDrain), action);
                }
            }
            return FluidStack.EMPTY;
        }

    }

    public static class RebornEnergyHandler implements IEnergyStorage {

        final EnergyStorage storage;

        public RebornEnergyHandler(EnergyStorage storage) {

            this.storage = storage;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {

            if (maxReceive <= 0 || !storage.supportsInsertion()) {
                return 0;
            }
            try (Transaction tx = open()) {
                long done = storage.insert(maxReceive, tx);
                if (!simulate) {
                    tx.commit();
                }
                return (int) done;
            }
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {

            if (maxExtract <= 0 || !storage.supportsExtraction()) {
                return 0;
            }
            try (Transaction tx = open()) {
                long done = storage.extract(maxExtract, tx);
                if (!simulate) {
                    tx.commit();
                }
                return (int) done;
            }
        }

        @Override
        public int getEnergyStored() {

            return (int) Math.min(Integer.MAX_VALUE, storage.getAmount());
        }

        @Override
        public int getMaxEnergyStored() {

            return (int) Math.min(Integer.MAX_VALUE, storage.getCapacity());
        }

        @Override
        public boolean canExtract() {

            return storage.supportsExtraction();
        }

        @Override
        public boolean canReceive() {

            return storage.supportsInsertion();
        }

    }

    /** Another mod's energy item: works on a copy through an item context and writes the result back on execute. */
    static class StackEnergyHandler implements IEnergyStorage {

        final ItemStack stack;

        StackEnergyHandler(ItemStack stack) {

            this.stack = stack;
        }

        private int run(int amount, boolean insert, boolean simulate) {

            if (amount <= 0) {
                return 0;
            }
            ContainerItemContext ctx = ContainerItemContext.withInitial(stack);
            EnergyStorage storage = EnergyStorage.ITEM.find(stack, ctx);
            if (storage == null) {
                return 0;
            }
            long done;
            try (Transaction tx = open()) {
                done = insert ? storage.insert(amount, tx) : storage.extract(amount, tx);
                tx.commit();
            }
            if (!simulate && done > 0) {
                ItemStack result = ctx.getItemVariant().toStack((int) ctx.getAmount());
                if (result.getItem() == stack.getItem()) {
                    stack.setTag(result.getTag());
                }
            }
            return (int) done;
        }

        private EnergyStorage peek() {

            return EnergyStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {

            return run(maxReceive, true, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {

            return run(maxExtract, false, simulate);
        }

        @Override
        public int getEnergyStored() {

            EnergyStorage storage = peek();
            return storage == null ? 0 : (int) Math.min(Integer.MAX_VALUE, storage.getAmount());
        }

        @Override
        public int getMaxEnergyStored() {

            EnergyStorage storage = peek();
            return storage == null ? 0 : (int) Math.min(Integer.MAX_VALUE, storage.getCapacity());
        }

        @Override
        public boolean canExtract() {

            EnergyStorage storage = peek();
            return storage != null && storage.supportsExtraction();
        }

        @Override
        public boolean canReceive() {

            EnergyStorage storage = peek();
            return storage != null && storage.supportsInsertion();
        }

    }

    /** Another mod's fluid container: works on a copy of the stack; the result is {@link #getContainer()}. */
    static class StackFluidHandler implements IFluidHandlerItem {

        ItemStack container;

        StackFluidHandler(ItemStack stack) {

            this.container = stack.copy();
        }

        @Nonnull
        @Override
        public ItemStack getContainer() {

            return container;
        }

        private <R> R run(java.util.function.BiFunction<StorageFluidHandler, FluidAction, R> op, FluidAction action) {

            ContainerItemContext ctx = ContainerItemContext.withInitial(container);
            Storage<FluidVariant> storage = FluidStorage.ITEM.find(container, ctx);
            if (storage == null) {
                return op.apply(new StorageFluidHandler(Storage.empty()), SIMULATE);
            }
            R result = op.apply(new StorageFluidHandler(storage), EXECUTE);
            if (action.execute()) {
                container = ctx.getItemVariant().toStack((int) ctx.getAmount());
            }
            return result;
        }

        @Override
        public int getTanks() {

            return run((h, a) -> h.getTanks(), SIMULATE);
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {

            return run((h, a) -> h.getFluidInTank(tank), SIMULATE);
        }

        @Override
        public int getTankCapacity(int tank) {

            return run((h, a) -> h.getTankCapacity(tank), SIMULATE);
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {

            return run((h, a) -> h.isFluidValid(tank, stack), SIMULATE);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            return run((h, a) -> h.fill(resource, a), action);
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            return run((h, a) -> h.drain(resource, a), action);
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            return run((h, a) -> h.drain(maxDrain, a), action);
        }

    }
    // endregion

}
