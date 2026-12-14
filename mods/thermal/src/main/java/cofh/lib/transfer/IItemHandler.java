package cofh.lib.transfer;

import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * CoFH's internal slotted inventory interface. At block and item boundaries {@link FabricTransfer} adapts it to and
 * from the Fabric Transfer API.
 */
public interface IItemHandler {

    /** A handler with no slots. */
    IItemHandler EMPTY = new IItemHandler() {

        @Override
        public int getSlots() {

            return 0;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {

            return ItemStack.EMPTY;
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

            return stack;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {

            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {

            return 0;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {

            return false;
        }
    };

    int getSlots();

    @Nonnull
    ItemStack getStackInSlot(int slot);

    @Nonnull
    ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate);

    @Nonnull
    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, @Nonnull ItemStack stack);

}
