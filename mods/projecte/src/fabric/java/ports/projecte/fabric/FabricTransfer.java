/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToLongFunction;
import moze_intel.projecte.capability.IItemHandlerProvider;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;
import ports.projecte.inventory.IItemHandler;
import ports.projecte.inventory.IItemHandlerModifiable;

/**
 * Bridges ProjectE's item handlers with the Fabric Transfer API, in both directions.
 * <p>
 * Item handlers only simulate or execute. The storages exposing ProjectE's item handlers execute each move at once,
 * so the handler's slots stay the only record of what they hold, and undo it if the transaction aborts (see
 * {@link SlotJournal}). Any number of storages looked up for the same handler, or for handlers sharing slots, therefore
 * see each other's moves.
 */
public final class FabricTransfer {

    private static Set<BlockEntityType<?>> exported = Set.of();

    private FabricTransfer() {
    }

    /**
     * Exposes the item handlers of ProjectE's block entities through {@code ItemStorage.SIDED}.
     */
    static void registerBlockEntityLookups(Set<String> namespaces) {
        BlockEntityType<?>[] types = Registry.BLOCK_ENTITY_TYPE.entrySet().stream()
              .filter(entry -> namespaces.contains(entry.getKey().location().getNamespace()))
              .map(Map.Entry::getValue)
              .toArray(BlockEntityType<?>[]::new);
        exported = Set.of(types);
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, side) -> {
            if (blockEntity instanceof IItemHandlerProvider provider) {
                IItemHandler handler = provider.getItemHandler(side);
                return handler == null ? null : asStorage(handler);
            }
            return null;
        }, types);
    }

    /**
     * Another mod's block entity's item storage, from the Fabric Transfer API, as an item handler. A {@code null} side
     * asks for the whole inventory, which only plain {@link Container}s can give, since {@code ItemStorage.SIDED} needs a
     * side on Fabric API 0.77.
     */
    @Nullable
    public static IItemHandler foreignItemHandler(BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity.getLevel() == null || exported.contains(blockEntity.getType())) {
            return null;
        }
        Storage<ItemVariant> storage;
        if (side == null) {
            storage = blockEntity instanceof Container container ? InventoryStorage.of(container, null) : null;
        } else {
            storage = ItemStorage.SIDED.find(blockEntity.getLevel(), blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity, side);
        }
        return storage == null ? null : new StorageItemHandler(storage);
    }

    /**
     * Runs an operation in a transaction that commits only when {@code simulate} is false, nested in the current
     * thread's transaction if there is one.
     */
    static long transact(boolean simulate, ToLongFunction<Transaction> operation) {
        TransactionContext current = Transaction.getCurrentUnsafe();
        try (Transaction transaction = current == null ? Transaction.openOuter() : current.openNested()) {
            long result = operation.applyAsLong(transaction);
            if (!simulate) {
                transaction.commit();
            }
            return result;
        }
    }

    static int clampToInt(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }

    /**
     * A Transfer API view of a block entity's item handler. Every ProjectE handler can set its slots, which is what
     * undoing an aborted transaction needs; a handler that cannot is not exposed rather than risk an undo that fails.
     */
    @Nullable
    private static Storage<ItemVariant> asStorage(IItemHandler handler) {
        if (!(handler instanceof IItemHandlerModifiable modifiable)) {
            return null;
        }
        List<HandlerSlotStorage> slots = new ArrayList<>(modifiable.getSlots());
        for (int slot = 0; slot < modifiable.getSlots(); slot++) {
            slots.add(new HandlerSlotStorage(modifiable, slot));
        }
        return new CombinedStorage<>(slots);
    }

    /**
     * One slot of a ProjectE item handler. Moves execute on the handler at once, after the handler has simulated them,
     * and are journalled so an aborted transaction puts the slot back. Nothing is held back for commit, so there is no
     * commit-time move that could fail, and a second view of the same slot sees the first view's moves.
     */
    private static final class HandlerSlotStorage implements SingleSlotStorage<ItemVariant> {

        private final IItemHandlerModifiable handler;
        private final int slot;

        HandlerSlotStorage(IItemHandlerModifiable handler, int slot) {
            this.handler = handler;
            this.slot = slot;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            int requested = clampToInt(maxAmount);
            if (requested == 0) {
                return 0;
            }
            int accepted = requested - handler.insertItem(slot, resource.toStack(requested), true).getCount();
            if (accepted <= 0) {
                return 0;
            }
            SlotJournal.record(transaction, handler, slot);
            return accepted - handler.insertItem(slot, resource.toStack(accepted), false).getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            int requested = clampToInt(maxAmount);
            if (requested == 0 || !resource.matches(handler.getStackInSlot(slot))) {
                return 0;
            }
            ItemStack simulated = handler.extractItem(slot, requested, true);
            if (simulated.isEmpty() || !resource.matches(simulated)) {
                return 0;
            }
            ItemStack before = SlotJournal.record(transaction, handler, slot);
            ItemStack extracted = handler.extractItem(slot, simulated.getCount(), false);
            if (extracted.isEmpty() || !resource.matches(extracted)) {
                // The handler disagreed with its own simulation: put the slot back and move nothing.
                handler.setStackInSlot(slot, before.copy());
                return 0;
            }
            return extracted.getCount();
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
            int limit = handler.getSlotLimit(slot);
            return stack.isEmpty() ? limit : Math.min(limit, stack.getMaxStackSize());
        }
    }

    /**
     * The undo log for slot changes made inside Fabric transactions: each entry is a slot's contents before one change.
     * There is one log per open transaction. An abort restores its entries newest first; a nested commit hands them to
     * the enclosing transaction. A single log, rather than a snapshot per storage, keeps the undo order exact even when
     * several storages (two lookups, or two sides' handlers over the same slots) change the same slot.
     */
    private static final class SlotJournal implements TransactionContext.CloseCallback {

        private static final ThreadLocal<Map<TransactionContext, SlotJournal>> OPEN = ThreadLocal.withInitial(IdentityHashMap::new);

        private final List<Entry> entries = new ArrayList<>();

        /** Records {@code slot}'s contents before a change and returns them. */
        static ItemStack record(TransactionContext transaction, IItemHandlerModifiable handler, int slot) {
            ItemStack before = handler.getStackInSlot(slot).copy();
            journal(transaction).entries.add(new Entry(handler, slot, before));
            return before;
        }

        private static SlotJournal journal(TransactionContext transaction) {
            return OPEN.get().computeIfAbsent(transaction, open -> {
                SlotJournal journal = new SlotJournal();
                open.addCloseCallback(journal);
                return journal;
            });
        }

        @Override
        public void onClose(TransactionContext transaction, TransactionContext.Result result) {
            OPEN.get().remove(transaction);
            if (result.wasAborted()) {
                for (int i = entries.size() - 1; i >= 0; i--) {
                    Entry entry = entries.get(i);
                    entry.handler().setStackInSlot(entry.slot(), entry.before().copy());
                }
            } else if (transaction.nestingDepth() > 0) {
                journal(transaction.getOpenTransaction(transaction.nestingDepth() - 1)).entries.addAll(entries);
            }
        }

        private record Entry(IItemHandlerModifiable handler, int slot, ItemStack before) {
        }
    }

    private record StorageItemHandler(Storage<ItemVariant> storage) implements IItemHandler {

        @Override
        public int getSlots() {
            int count = 0;
            for (StorageView<ItemVariant> ignored : storage) {
                count++;
            }
            return Math.max(1, count);
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            StorageView<ItemVariant> view = view(slot);
            return view == null || view.isResourceBlank() ? ItemStack.EMPTY : view.getResource().toStack(clampToInt(view.getAmount()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !storage.supportsInsertion()) {
                return stack;
            }
            Storage<ItemVariant> target = view(slot) instanceof SingleSlotStorage<ItemVariant> single ? single : storage;
            ItemVariant resource = ItemVariant.of(stack);
            long inserted = transact(simulate, transaction -> target.insert(resource, stack.getCount(), transaction));
            if (inserted <= 0) {
                return stack;
            }
            return inserted >= stack.getCount() ? ItemStack.EMPTY : resource.toStack(stack.getCount() - (int) inserted);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            StorageView<ItemVariant> view = view(slot);
            if (amount <= 0 || view == null || view.isResourceBlank()) {
                return ItemStack.EMPTY;
            }
            ItemVariant resource = view.getResource();
            long extracted = transact(simulate, transaction -> view.extract(resource, amount, transaction));
            return extracted > 0 ? resource.toStack((int) extracted) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            StorageView<ItemVariant> view = view(slot);
            return view == null ? 64 : clampToInt(view.getCapacity());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }

        @Nullable
        private StorageView<ItemVariant> view(int slot) {
            int index = 0;
            for (StorageView<ItemVariant> view : storage) {
                if (index++ == slot) {
                    return view;
                }
            }
            return null;
        }
    }
}
