package cofh.thermaldynamics.util;

import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IItemHandler;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The inventory helpers of CoFH Core 1.12 ({@code InventoryHelper}, {@code ItemHelper}) the item ducts used, on
 * CoFH's 1.19 {@link IItemHandler}.
 */
public final class InventoryHelper {

    private InventoryHelper() {

    }

    /** Offers the stack to every slot in turn; returns what is left. */
    public static ItemStack insertStackIntoInventory(IItemHandler handler, ItemStack stack, boolean simulate) {

        if (handler == null || stack.isEmpty()) {
            return stack;
        }
        if (handler instanceof FabricTransfer.StorageItemHandler) {
            // Fabric storages ignore the slot: one insertion offers the stack to the whole inventory.
            return handler.insertItem(0, stack, simulate);
        }
        for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
            stack = handler.insertItem(slot, stack, simulate);
        }
        return stack;
    }

    /** Same item and tag (1.12 also compared metadata, which no longer exists). */
    public static boolean itemsIdentical(ItemStack a, ItemStack b) {

        if (a.isEmpty() || b.isEmpty()) {
            return a.isEmpty() && b.isEmpty();
        }
        return ItemStack.isSameItemSameTags(a, b);
    }

    public static ItemStack cloneStack(ItemStack stack) {

        return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }

    public static boolean itemsEqualWithMetadata(ItemStack a, ItemStack b, boolean checkNBT) {

        return checkNBT ? ItemStack.isSameItemSameTags(a, b) : ItemStack.isSame(a, b);
    }

    /** Writes a stack keeping counts above 127 (CoFH 1.12 stored the count as an int). */
    public static CompoundTag writeItemStackToNBT(ItemStack stack, CompoundTag tag) {

        stack.save(tag);
        tag.putInt("IntCount", stack.getCount());
        return tag;
    }

    public static ItemStack readItemStackFromNBT(CompoundTag tag) {

        ItemStack stack = ItemStack.of(tag);
        if (!stack.isEmpty() && tag.contains("IntCount")) {
            stack.setCount(tag.getInt("IntCount"));
        }
        return stack;
    }

    /** Whether two handlers reach the same inventory (Fabric storages get a fresh wrapper per lookup). */
    public static boolean sameHandler(@Nullable IItemHandler a, @Nullable IItemHandler b) {

        if (a == null || b == null) {
            return false;
        }
        if (a == b || a.equals(b)) {
            return true;
        }
        return a instanceof FabricTransfer.StorageItemHandler sa && b instanceof FabricTransfer.StorageItemHandler sb && sa.storage().equals(sb.storage());
    }

    @Nullable
    public static IItemHandler getItemHandlerCap(@Nullable BlockEntity tile, @Nullable Direction side) {

        return tile == null || tile.isRemoved() ? null : FabricTransfer.getItemHandler(tile, side);
    }

    public static boolean hasItemHandlerCap(@Nullable BlockEntity tile, @Nullable Direction side) {

        return getItemHandlerCap(tile, side) != null;
    }

    public static ItemStack cloneStack(ItemStack stack, int count) {

        if (stack.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    /** A slotted inventory with Forge {@code ItemStackHandler} insertion rules, used for simulations. */
    public static class StackHandler implements IItemHandler {

        protected final java.util.List<ItemStack> stacks;

        public StackHandler(java.util.List<ItemStack> stacks) {

            this.stacks = stacks;
        }

        @Override
        public int getSlots() {

            return stacks.size();
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {

            return stacks.get(slot);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack existing = stacks.get(slot);
            int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
            if (!existing.isEmpty()) {
                if (!ItemStack.isSameItemSameTags(stack, existing)) {
                    return stack;
                }
                limit -= existing.getCount();
            }
            if (limit <= 0) {
                return stack;
            }
            boolean reachedLimit = stack.getCount() > limit;
            if (!simulate) {
                if (existing.isEmpty()) {
                    stacks.set(slot, reachedLimit ? cloneStack(stack, limit) : stack);
                } else {
                    existing.grow(reachedLimit ? limit : stack.getCount());
                }
            }
            return reachedLimit ? cloneStack(stack, stack.getCount() - limit) : ItemStack.EMPTY;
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

            return true;
        }

    }

}
