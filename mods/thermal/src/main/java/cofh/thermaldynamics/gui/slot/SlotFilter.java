package cofh.thermaldynamics.gui.slot;

import cofh.lib.inventory.container.slot.SlotFalseCopy;
import cofh.thermaldynamics.duct.attachments.filter.IFilterConfig;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/**
 * A ghost slot showing one of an attachment filter's stacks (1.12's {@code SlotFilter}). Clicking copies the carried
 * stack (count 1) into the filter without taking it; the filter stacks live in the attachment, not in a container.
 */
public class SlotFilter extends SlotFalseCopy {

    protected final IFilterConfig filter;

    public SlotFilter(IFilterConfig filter, int slotIndex, int x, int y) {

        this(filter, null, slotIndex, x, y);
    }

    /**
     * @param owner the duct holding the attachment, marked changed on the server when a filter stack changes.
     */
    public SlotFilter(IFilterConfig filter, @Nullable BlockEntity owner, int slotIndex, int x, int y) {

        super(new FilterContainer(filter, owner), slotIndex, x, y);
        this.filter = filter;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {

        return !stack.isEmpty();
    }

    @Override
    public void set(ItemStack stack) {

        // As 1.12's putStack: an empty stack always clears the slot.
        if (!stack.isEmpty() && !mayPlace(stack)) {
            return;
        }
        if (!stack.isEmpty()) {
            stack.setCount(1);
        }
        container.setItem(getContainerSlot(), stack);
        setChanged();
    }

    @Override
    public int getMaxStackSize() {

        return 1;
    }

    @Override
    public ItemStack remove(int amount) {

        return ItemStack.EMPTY;
    }

    @Override
    public boolean mayPickup(Player player) {

        return false;
    }

    /**
     * Exposes the filter's stack array as a {@link Container} for the vanilla slot machinery.
     */
    static class FilterContainer implements Container {

        private final IFilterConfig filter;
        @Nullable
        private final BlockEntity owner;

        FilterContainer(IFilterConfig filter, @Nullable BlockEntity owner) {

            this.filter = filter;
            this.owner = owner;
        }

        @Override
        public int getContainerSize() {

            return filter.getFilterStacks().length;
        }

        @Override
        public boolean isEmpty() {

            for (ItemStack stack : filter.getFilterStacks()) {
                if (!stack.isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {

            ItemStack[] stacks = filter.getFilterStacks();
            return slot >= 0 && slot < stacks.length ? stacks[slot] : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {

            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {

            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {

            ItemStack[] stacks = filter.getFilterStacks();
            if (slot < 0 || slot >= stacks.length) {
                return;
            }
            synchronized (stacks) {
                stacks[slot] = stack;
            }
        }

        @Override
        public void setChanged() {

            filter.onChange();
            if (owner != null && owner.getLevel() != null && !owner.getLevel().isClientSide) {
                owner.setChanged();
            }
        }

        @Override
        public boolean stillValid(Player player) {

            return true;
        }

        @Override
        public void clearContent() {

            ItemStack[] stacks = filter.getFilterStacks();
            synchronized (stacks) {
                java.util.Arrays.fill(stacks, ItemStack.EMPTY);
            }
            setChanged();
        }

    }

}
