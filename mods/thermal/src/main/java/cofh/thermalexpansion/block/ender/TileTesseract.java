package cofh.thermalexpansion.block.ender;

import cofh.core.network.packet.client.TileStatePacket;
import cofh.lib.api.block.entity.ITickableTile;
import cofh.lib.api.control.IRedstoneControllable.ControlMode;
import cofh.lib.client.model.ModelData;
import cofh.lib.client.model.ModelProperty;
import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IEnergyStorage;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.util.Utils;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermal.lib.block.entity.AugmentableBlockEntity;
import cofh.thermalexpansion.block.ender.TesseractRegistry.Resource;
import cofh.thermalexpansion.gui.container.ender.ContainerTesseract;
import cofh.thermalexpansion.init.TETesseract;
import cofh.core.util.control.RedstoneControlModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import team.reborn.energy.api.EnergyStorage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Thermal Expansion 4 (1.7.10)'s Tesseract ({@code TileTesseract}): every Tesseract tuned to the same frequency on the
 * same channel is linked, in any dimension, while its chunk is loaded. Items, fluids and energy put into a sending
 * Tesseract arrive at once at the linked receiving Tesseracts (round robin), which push them into their neighbours
 * (round robin over the sides, never into another Tesseract). Each resource has its own mode: send, receive, both or
 * blocked (1.7.10 {@code TransferMode}). Public Tesseracts share one channel; private, friends and team Tesseracts
 * use their owner's channel. Redstone control (default: works without a signal, 1.7.10 {@code ControlMode.LOW})
 * stops sending and receiving.
 * <p>
 * Port: energy is Team Reborn Energy and items and fluids the Fabric Transfer API. A Tesseract is a transaction
 * participant: what is put into it goes, inside the same transaction, into the receivers' neighbours, so it only takes
 * what they can take, simulations are exact and nothing is stored (as in 1.7.10, which kept at most one item stack it
 * could not deliver). Thermal's own blocks reach it through cofh.lib handlers that wrap one transaction each.
 */
public class TileTesseract extends AugmentableBlockEntity implements ITickableTile.IServerTickable {

    public static final byte MODE_SEND = 0;
    public static final byte MODE_RECV = 1;
    public static final byte MODE_SENDRECV = 2;
    public static final byte MODE_BLOCKED = 3;

    /** The frame shows its active (animated) texture: tuned and enabled by redstone (1.7.10 {@code RenderTesseract}). */
    public static final ModelProperty<Boolean> FRAME_ACTIVE = new ModelProperty<>();
    /** The core is the starfield (tuned) rather than still Resonant Ender. */
    public static final ModelProperty<Boolean> CORE_ACTIVE = new ModelProperty<>();

    public static final String TAG_FREQUENCY = "Frequency";
    /** 1.7.10 block entity key prefixes of the trackers ({@code Item.Adj}, {@code Item.Rem}...). */
    private static final String[] TRACKER_KEYS = {"Item", "Fluid", "Energy"};
    /** 1.7.10 item tag keys (the block entity uses {@code Item.Mode} etc.). */
    public static final String TAG_ITEM_MODE_ITEMS = "ModeItems";
    public static final String TAG_ITEM_MODE_FLUID = "ModeFluid";
    public static final String TAG_ITEM_MODE_ENERGY = "ModeEnergy";

    protected int frequency = -1;
    public byte modeItem = MODE_RECV;
    public byte modeFluid = MODE_RECV;
    public byte modeEnergy = MODE_RECV;

    /** 1.7.10's {@code itemTrackerRemote} etc. (the receiver used last) and {@code itemTrackerAdjacent} etc. (next side). */
    protected final int[] remoteTracker = new int[Resource.VALUES.length];
    protected final int[] adjacentTracker = new int[Resource.VALUES.length];

    private final boolean[] sending = new boolean[Resource.VALUES.length];

    @Nullable
    private String regChannel;
    private int regFrequency = -1;

    public TileTesseract(BlockPos pos, BlockState state) {

        super(TETesseract.TESSERACT_TILE.get(), pos, state);
        redstoneControl = new RedstoneControlModule(this) {

            {
                mode = ControlMode.LOW;
            }
        };
        redstoneControl.setEnabled(() -> redstoneControlFeature);
    }

    // region STATE
    public int getFrequency() {

        return frequency;
    }

    public byte getMode(Resource resource) {

        return switch (resource) {
            case ITEMS -> modeItem;
            case FLUID -> modeFluid;
            case ENERGY -> modeEnergy;
        };
    }

    public void setMode(Resource resource, byte mode) {

        mode = (byte) Math.floorMod(mode, 4);
        switch (resource) {
            case ITEMS -> modeItem = mode;
            case FLUID -> modeFluid = mode;
            case ENERGY -> modeEnergy = mode;
        }
    }

    public boolean modeSend(Resource resource) {

        byte mode = getMode(resource);
        return mode == MODE_SEND || mode == MODE_SENDRECV;
    }

    public boolean modeReceive(Resource resource) {

        byte mode = getMode(resource);
        return mode == MODE_RECV || mode == MODE_SENDRECV;
    }

    /** 1.7.10 {@code getChannelString}: public Tesseracts share one channel, the others use their owner's. */
    public String channel() {

        return getAccess().isPublic() || !hasSecurity() ? TesseractRegistry.PUBLIC : getOwner().getId().toString();
    }

    /** Tunes the Tesseract (server side); -1 clears the frequency (1.7.10 {@code setTileInfo}). */
    public void setFrequency(int frequency) {

        frequency = frequency < 0 ? -1 : Math.min(frequency, TesseractFrequencies.MAX_FREQUENCY);
        if (this.frequency == frequency) {
            return;
        }
        this.frequency = frequency;
        boolean prevActive = isActive;
        isActive = frequency >= 0;
        updateRegistration();
        if (level != null && !level.isClientSide) {
            setChanged();
            if (prevActive != isActive) {
                TileStatePacket.sendToClient(this);
            }
            onControlUpdate();
        }
    }

    /** Applies the frequency and modes chosen in the screen (server side). */
    public void applySettings(int frequency, byte modeItem, byte modeFluid, byte modeEnergy) {

        setMode(Resource.ITEMS, modeItem);
        setMode(Resource.FLUID, modeFluid);
        setMode(Resource.ENERGY, modeEnergy);
        if (this.frequency == frequency || frequency > TesseractFrequencies.MAX_FREQUENCY) {
            setChanged();
            onControlUpdate();
        } else {
            setFrequency(frequency);
        }
    }

    boolean canReceive(Resource resource) {

        return frequency >= 0 && level != null && !isRemoved() && modeReceive(resource) && !sending[resource.ordinal()] && redstoneControl.getState();
    }

    protected boolean canSend(Resource resource) {

        return frequency >= 0 && level != null && !level.isClientSide && !isRemoved() && modeSend(resource) && redstoneControl.getState();
    }

    /** Whether the frame shows its active texture (1.7.10: tuned and enabled by redstone). */
    public boolean isFrameActive() {

        return isActive && redstoneControl.getState();
    }
    // endregion

    // region REGISTRY
    /** Re-registers under the current channel and frequency (server side). */
    protected void updateRegistration() {

        if (level == null || level.isClientSide) {
            return;
        }
        String channel = channel();
        boolean wanted = frequency >= 0 && !isRemoved();
        if (wanted && channel.equals(regChannel) && frequency == regFrequency) {
            return;
        }
        unregister();
        if (wanted) {
            TesseractRegistry.add(this, channel, frequency);
            regChannel = channel;
            regFrequency = frequency;
        }
    }

    protected void unregister() {

        if (regChannel != null) {
            TesseractRegistry.remove(this, regChannel, regFrequency);
            regChannel = null;
            regFrequency = -1;
        }
    }

    @Override
    public void onLoad() {

        super.onLoad();
        updateRegistration();
    }

    /** Broken, or its chunk unloaded (1.7.10 {@code invalidate}/{@code onChunkUnload}). */
    @Override
    public void setRemoved() {

        super.setRemoved();
        if (level != null && !level.isClientSide) {
            unregister();
        }
    }

    @Override
    public void onControlUpdate() {

        super.onControlUpdate();
        updateRegistration();
    }
    // endregion

    @Override
    public void tickServer() {

        updateRegistration();
        if (hasPending()) {
            flushPending();
        }
    }

    // region SENDING
    /*
     * The Tesseract is a Fabric Transfer API participant: a send runs inside the caller's transaction and inserts into
     * the receivers' neighbours with that same transaction, so simulations are exact and aborted transfers undo
     * themselves. Thermal's own blocks, which use cofh.lib's handlers, get handlers that open a transaction around it.
     */

    /** The order to try {@code size} receivers in, starting after the last one used (1.7.10 trackers). */
    private static int start(int tracker, int size) {

        return size <= 0 ? 0 : Math.floorMod(tracker + 1, size);
    }

    /** One receiver pushing into its neighbours; returns the amount moved. */
    @FunctionalInterface
    private interface Push {

        long push(TileTesseract receiver, long amount, TransactionContext tx);

    }

    private long send(Resource resource, long amount, TransactionContext tx, Push push) {

        if (amount <= 0 || !TesseractRegistry.enter(resource)) {
            return 0;
        }
        int r = resource.ordinal();
        sending[r] = true;
        try {
            List<TileTesseract> outputs = TesseractRegistry.receivers(this, resource);
            int size = outputs.size();
            int start = start(remoteTracker[r], size);
            long left = amount;
            int used = -1;
            for (int n = 0; n < size && left > 0; ++n) {
                int i = (start + n) % size;
                long moved = outputs.get(i).pushChecked(push, left, tx);
                if (moved > 0) {
                    left -= moved;
                    used = i;
                }
            }
            if (used >= 0) {
                int last = used;
                tx.addOuterCloseCallback(result -> {
                    if (result.wasCommitted()) {
                        remoteTracker[r] = last;
                    }
                });
            }
            return amount - left;
        } finally {
            sending[r] = false;
            TesseractRegistry.exit(resource);
        }
    }

    private long pushChecked(Push push, long amount, TransactionContext tx) {

        return level == null || isRemoved() ? 0 : push.push(this, amount, tx);
    }

    public long sendEnergy(long amount, TransactionContext tx) {

        return send(Resource.ENERGY, amount, tx, (receiver, left, t) -> receiver.pushEnergy(left, t));
    }

    public long sendFluid(FluidVariant fluid, long droplets, TransactionContext tx) {

        return fluid.isBlank() ? 0 : send(Resource.FLUID, droplets, tx, (receiver, left, t) -> receiver.pushFluid(fluid, left, t));
    }

    public long sendItems(ItemVariant item, long count, TransactionContext tx) {

        return item.isBlank() ? 0 : send(Resource.ITEMS, count, tx, (receiver, left, t) -> receiver.pushItems(item, left, t));
    }
    // endregion

    // region RECEIVING
    /** A neighbour this receiver may push into: loaded, and not another Tesseract (1.7.10 skipped those too). */
    @Nullable
    private BlockPos target(Direction dir) {

        BlockPos pos = worldPosition.relative(dir);
        if (level == null || !level.isLoaded(pos) || level.getBlockEntity(pos) instanceof TileTesseract) {
            return null;
        }
        return pos;
    }

    /** Round robin over the six sides, starting after the side used last (1.7.10 adjacent trackers). */
    private <S> long push(Resource resource, long amount, TransactionContext tx, BlockApiLookup<S, Direction> lookup, StoragePush<S> insert) {

        int r = resource.ordinal();
        long left = amount;
        int used = -1;
        for (int n = 0; n < 6 && left > 0; ++n) {
            int side = (adjacentTracker[r] + n) % 6;
            Direction dir = Direction.from3DDataValue(side);
            BlockPos pos = target(dir);
            S storage = pos == null ? null : lookup.find(level, pos, dir.getOpposite());
            if (storage == null) {
                continue;
            }
            long moved = insert.insert(storage, left, tx);
            if (moved > 0) {
                left -= moved;
                used = side;
            }
        }
        if (used >= 0) {
            int next = (used + 1) % 6;
            tx.addOuterCloseCallback(result -> {
                if (result.wasCommitted()) {
                    adjacentTracker[r] = next;
                }
            });
        }
        return amount - left;
    }

    @FunctionalInterface
    private interface StoragePush<S> {

        long insert(S storage, long amount, TransactionContext tx);

    }

    long pushEnergy(long amount, TransactionContext tx) {

        return push(Resource.ENERGY, amount, tx, EnergyStorage.SIDED, (storage, left, t) -> storage.supportsInsertion() ? storage.insert(left, t) : 0);
    }

    long pushFluid(FluidVariant fluid, long droplets, TransactionContext tx) {

        return push(Resource.FLUID, droplets, tx, FluidStorage.SIDED, (storage, left, t) -> storage.supportsInsertion() ? storage.insert(fluid, left, t) : 0);
    }

    long pushItems(ItemVariant item, long count, TransactionContext tx) {

        return push(Resource.ITEMS, count, tx, ItemStorage.SIDED, (storage, left, t) -> storage.supportsInsertion() ? storage.insert(item, left, t) : 0);
    }
    // endregion

    // region PENDING
    /*
     * A Fabric transaction's outer close callbacks may not open transactions, so a cofh.lib handler asked to execute
     * a transfer there (an adapter applying what it promised in a transaction, such as a Thermal Dynamics itemduct
     * delivering a routed stack) cannot reach the receivers at once. It keeps what it was given and sends it on the
     * next tick; like 1.7.10's one item slot, a Tesseract with something waiting takes no more of that resource.
     * Waiting items are dropped when the Tesseract is broken.
     */
    protected final List<ItemStack> pendingItems = new ArrayList<>();
    protected final List<FluidStack> pendingFluids = new ArrayList<>();
    protected long pendingEnergy;

    protected boolean hasPending(Resource resource) {

        return switch (resource) {
            case ITEMS -> !pendingItems.isEmpty();
            case FLUID -> !pendingFluids.isEmpty();
            case ENERGY -> pendingEnergy > 0;
        };
    }

    protected boolean hasPending() {

        return !pendingItems.isEmpty() || !pendingFluids.isEmpty() || pendingEnergy > 0;
    }

    /** Whether a cofh.lib handler may open a transaction now (not inside a transaction's close callbacks). */
    private static boolean canTransact() {

        Transaction.Lifecycle lifecycle = Transaction.getLifecycle();
        return lifecycle == Transaction.Lifecycle.NONE || lifecycle == Transaction.Lifecycle.OPEN;
    }

    protected void flushPending() {

        if (!canTransact() || !redstoneControl.getState()) {
            return;
        }
        try (Transaction tx = FabricTransfer.open()) {
            if (pendingEnergy > 0) {
                pendingEnergy -= sendEnergy(pendingEnergy, tx);
            }
            for (Iterator<FluidStack> it = pendingFluids.iterator(); it.hasNext(); ) {
                FluidStack fluid = it.next();
                int moved = FluidStack.fromDroplets(sendFluid(fluid.variant(), FluidStack.toDroplets(fluid.getAmount()), tx));
                fluid.shrink(moved);
                if (fluid.isEmpty()) {
                    it.remove();
                }
            }
            for (Iterator<ItemStack> it = pendingItems.iterator(); it.hasNext(); ) {
                ItemStack stack = it.next();
                stack.shrink((int) sendItems(ItemVariant.of(stack), stack.getCount(), tx));
                if (stack.isEmpty()) {
                    it.remove();
                }
            }
            tx.commit();
        }
        setChanged();
    }
    // endregion

    // region HANDLERS
    /** Team Reborn Energy: insert only, stores nothing (1.7.10 {@code getMaxEnergyStored} was 0 too). */
    public final EnergyStorage fabricEnergy = new EnergyStorage() {

        @Override
        public boolean supportsInsertion() {

            return canSend(Resource.ENERGY);
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {

            return canSend(Resource.ENERGY) && !hasPending(Resource.ENERGY) ? sendEnergy(maxAmount, transaction) : 0;
        }

        @Override
        public boolean supportsExtraction() {

            return false;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {

            return 0;
        }

        @Override
        public long getAmount() {

            return 0;
        }

        @Override
        public long getCapacity() {

            return 0;
        }
    };

    public final Storage<FluidVariant> fabricFluid = new InsertionOnlyStorage<>() {

        @Override
        public boolean supportsInsertion() {

            return canSend(Resource.FLUID);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {

            return canSend(Resource.FLUID) && !hasPending(Resource.FLUID) ? sendFluid(resource, maxAmount, transaction) : 0;
        }
    };

    public final Storage<ItemVariant> fabricItems = new InsertionOnlyStorage<>() {

        @Override
        public boolean supportsInsertion() {

            return canSend(Resource.ITEMS);
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {

            return canSend(Resource.ITEMS) && !hasPending(Resource.ITEMS) ? sendItems(resource, maxAmount, transaction) : 0;
        }
    };

    protected final IEnergyStorage energyHandler = new IEnergyStorage() {

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {

            if (maxReceive <= 0 || !canSend(Resource.ENERGY) || hasPending(Resource.ENERGY)) {
                return 0;
            }
            if (!canTransact()) {
                if (simulate) {
                    return 0;
                }
                pendingEnergy += maxReceive;
                setChanged();
                return maxReceive;
            }
            try (Transaction tx = FabricTransfer.open()) {
                int moved = (int) sendEnergy(maxReceive, tx);
                if (!simulate) {
                    tx.commit();
                }
                return moved;
            }
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {

            return 0;
        }

        @Override
        public int getEnergyStored() {

            return 0;
        }

        @Override
        public int getMaxEnergyStored() {

            return 0;
        }

        @Override
        public boolean canExtract() {

            return false;
        }

        @Override
        public boolean canReceive() {

            return canSend(Resource.ENERGY);
        }
    };

    protected final IFluidHandler fluidHandler = new IFluidHandler() {

        @Override
        public int getTanks() {

            return 0;
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {

            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {

            return 0;
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {

            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            if (resource.isEmpty() || !canSend(Resource.FLUID) || hasPending(Resource.FLUID)) {
                return 0;
            }
            if (!canTransact()) {
                if (action.simulate()) {
                    return 0;
                }
                pendingFluids.add(resource.copy());
                setChanged();
                return resource.getAmount();
            }
            try (Transaction tx = FabricTransfer.open()) {
                int moved = FluidStack.fromDroplets(sendFluid(resource.variant(), FluidStack.toDroplets(resource.getAmount()), tx));
                if (action.execute()) {
                    tx.commit();
                }
                return moved;
            }
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            return FluidStack.EMPTY;
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            return FluidStack.EMPTY;
        }
    };

    /** 1.7.10's one insert-only slot. */
    protected final IItemHandler itemHandler = new IItemHandler() {

        @Override
        public int getSlots() {

            return 1;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {

            return pendingItems.isEmpty() ? ItemStack.EMPTY : pendingItems.get(0);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

            if (stack.isEmpty() || !canSend(Resource.ITEMS) || hasPending(Resource.ITEMS)) {
                return stack;
            }
            if (!canTransact()) {
                if (simulate) {
                    return stack;
                }
                pendingItems.add(stack.copy());
                setChanged();
                return ItemStack.EMPTY;
            }
            try (Transaction tx = FabricTransfer.open()) {
                int moved = (int) sendItems(ItemVariant.of(stack), stack.getCount(), tx);
                if (!simulate) {
                    tx.commit();
                }
                return moved <= 0 ? stack : cofh.core.util.helpers.ItemHelper.cloneStack(stack, stack.getCount() - moved);
            }
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {

            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {

            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

            return canSend(Resource.ITEMS);
        }
    };

    @Override
    public IEnergyStorage getEnergyStorage(@Nullable Direction side) {

        return energyHandler;
    }

    @Override
    public IFluidHandler getFluidHandler(@Nullable Direction side) {

        return fluidHandler;
    }

    @Override
    public IItemHandler getItemHandler(@Nullable Direction side) {

        return itemHandler;
    }
    // endregion

    // region PLACEMENT
    @Override
    protected boolean defaultRedstoneControlState() {

        return true;
    }

    @Override
    protected boolean keepItems() {

        return false;
    }

    @Override
    public void onPlacedBy(Level worldIn, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {

        // 1.7.10 BlockEnder#onBlockPlacedBy: a secured item is owned by whoever places it.
        if (SecurityHelper.hasSecurity(stack) && placer instanceof Player player && SecurityHelper.isDefaultProfile(getOwner())) {
            securityControl.setOwner(player.getGameProfile());
            securityControl.setAccess(SecurityHelper.getAccess(stack));
        }
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_FREQUENCY)) {
            modeItem = (byte) Math.floorMod(tag.getByte(TAG_ITEM_MODE_ITEMS), 4);
            modeFluid = (byte) Math.floorMod(tag.getByte(TAG_ITEM_MODE_FLUID), 4);
            modeEnergy = (byte) Math.floorMod(tag.getByte(TAG_ITEM_MODE_ENERGY), 4);
            frequency = Math.min(tag.getInt(TAG_FREQUENCY), TesseractFrequencies.MAX_FREQUENCY);
            isActive = frequency >= 0;
        }
        super.onPlacedBy(worldIn, pos, state, placer, stack);
        TileStatePacket.sendToClient(this);
    }

    /** 1.7.10 {@code getItemStackTag}: the frequency and modes travel with the item. */
    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(TAG_FREQUENCY, frequency);
        tag.putByte(TAG_ITEM_MODE_ITEMS, modeItem);
        tag.putByte(TAG_ITEM_MODE_FLUID, modeFluid);
        tag.putByte(TAG_ITEM_MODE_ENERGY, modeEnergy);
        return super.createItemStackTag(stack);
    }

    @Override
    public void onReplaced(BlockState state, Level worldIn, BlockPos pos, BlockState newState) {

        super.onReplaced(state, worldIn, pos, newState);
        pendingItems.forEach(stack -> Utils.dropItemStackIntoWorldWithRandomness(stack, worldIn, pos));
        pendingItems.clear();
    }

    @Override
    public boolean onActivatedDelegate(Level world, BlockPos pos, BlockState state, Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult result) {

        // 1.7.10 opened the screen; buckets are not emptied into the Tesseract by hand.
        return false;
    }
    // endregion

    // region GUI
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerTesseract(i, level, worldPosition, inventory, player);
    }

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder()
                .with(FRAME_ACTIVE, isFrameActive())
                .with(CORE_ACTIVE, isActive)
                .build();
    }
    // endregion

    // region NETWORK
    private void writeSettings(FriendlyByteBuf buffer) {

        buffer.writeInt(frequency);
        buffer.writeByte(modeItem);
        buffer.writeByte(modeFluid);
        buffer.writeByte(modeEnergy);
    }

    private void readSettings(FriendlyByteBuf buffer) {

        frequency = buffer.readInt();
        modeItem = buffer.readByte();
        modeFluid = buffer.readByte();
        modeEnergy = buffer.readByte();
        isActive = frequency >= 0;
    }

    @Override
    public FriendlyByteBuf getControlPacket(FriendlyByteBuf buffer) {

        super.getControlPacket(buffer);
        writeSettings(buffer);
        return buffer;
    }

    @Override
    public void handleControlPacket(FriendlyByteBuf buffer) {

        super.handleControlPacket(buffer);
        readSettings(buffer);
    }

    @Override
    public FriendlyByteBuf getGuiPacket(FriendlyByteBuf buffer) {

        super.getGuiPacket(buffer);
        writeSettings(buffer);
        return buffer;
    }

    @Override
    public void handleGuiPacket(FriendlyByteBuf buffer) {

        super.handleGuiPacket(buffer);
        readSettings(buffer);
    }

    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        super.getStatePacket(buffer);
        writeSettings(buffer);
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        super.handleStatePacket(buffer);
        readSettings(buffer);
    }

    @Override
    public void handleRedstonePacket(FriendlyByteBuf buffer) {

        boolean prev = isFrameActive();
        super.handleRedstonePacket(buffer);
        if (prev != isFrameActive() && level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
    // endregion

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        frequency = nbt.contains(TAG_FREQUENCY) ? nbt.getInt(TAG_FREQUENCY) : -1;
        modeItem = nbt.contains("Item.Mode") ? nbt.getByte("Item.Mode") : MODE_RECV;
        modeFluid = nbt.contains("Fluid.Mode") ? nbt.getByte("Fluid.Mode") : MODE_RECV;
        modeEnergy = nbt.contains("Energy.Mode") ? nbt.getByte("Energy.Mode") : MODE_RECV;
        for (Resource resource : Resource.VALUES) {
            adjacentTracker[resource.ordinal()] = Math.floorMod(nbt.getInt(TRACKER_KEYS[resource.ordinal()] + ".Adj"), 6);
            remoteTracker[resource.ordinal()] = nbt.getInt(TRACKER_KEYS[resource.ordinal()] + ".Rem");
        }
        pendingItems.clear();
        ListTag items = nbt.getList("PendingItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); ++i) {
            ItemStack stack = ItemStack.of(items.getCompound(i));
            if (!stack.isEmpty()) {
                pendingItems.add(stack);
            }
        }
        pendingFluids.clear();
        ListTag fluids = nbt.getList("PendingFluids", Tag.TAG_COMPOUND);
        for (int i = 0; i < fluids.size(); ++i) {
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(fluids.getCompound(i));
            if (!fluid.isEmpty()) {
                pendingFluids.add(fluid);
            }
        }
        pendingEnergy = nbt.getLong("PendingEnergy");
        isActive = frequency >= 0;
        updateRegistration();
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putInt(TAG_FREQUENCY, frequency);
        nbt.putByte("Item.Mode", modeItem);
        nbt.putByte("Fluid.Mode", modeFluid);
        nbt.putByte("Energy.Mode", modeEnergy);
        for (Resource resource : Resource.VALUES) {
            nbt.putInt(TRACKER_KEYS[resource.ordinal()] + ".Adj", adjacentTracker[resource.ordinal()]);
            nbt.putInt(TRACKER_KEYS[resource.ordinal()] + ".Rem", remoteTracker[resource.ordinal()]);
        }
        if (!pendingItems.isEmpty()) {
            ListTag items = new ListTag();
            pendingItems.forEach(stack -> items.add(stack.save(new CompoundTag())));
            nbt.put("PendingItems", items);
        }
        if (!pendingFluids.isEmpty()) {
            ListTag fluids = new ListTag();
            pendingFluids.forEach(fluid -> fluids.add(fluid.writeToNBT(new CompoundTag())));
            nbt.put("PendingFluids", fluids);
        }
        if (pendingEnergy > 0) {
            nbt.putLong("PendingEnergy", pendingEnergy);
        }
    }
    // endregion

}
