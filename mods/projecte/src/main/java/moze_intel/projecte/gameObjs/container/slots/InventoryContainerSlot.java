package moze_intel.projecte.gameObjs.container.slots;

import net.minecraft.world.item.ItemStack;
import ports.projecte.inventory.IItemHandler;
import ports.projecte.inventory.SlotItemHandler;

public class InventoryContainerSlot extends SlotItemHandler implements IInsertableSlot {

    public InventoryContainerSlot(IItemHandler itemHandler, int index, int x, int y) {
        super(itemHandler, index, x, y);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(getMaxStackSize(), stack.getMaxStackSize());
    }
}