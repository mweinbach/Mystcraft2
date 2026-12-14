package cofh.thermaldynamics.gui.slot;

import cofh.lib.inventory.container.slot.SlotFalseCopy;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The ghost slot choosing a Viaduct end point's icon (1.12's {@code SlotIcon}).
 */
public class SlotIcon extends SlotFalseCopy {

    private final DuctUnitTransport duct;

    public SlotIcon(int x, int y, DuctUnitTransport duct) {

        super(new SimpleContainer(1), 0, x, y);
        this.duct = duct;
    }

    @Override
    public ItemStack getItem() {

        return duct.data.item.copy();
    }

    @Override
    public boolean hasItem() {

        return !duct.data.item.isEmpty();
    }

    @Override
    public void set(ItemStack stack) {

        if (!stack.isEmpty()) {
            stack = stack.copy();
            stack.setCount(1);
        }
        if (!ItemStack.matches(stack, duct.data.item)) {
            duct.setIcon(stack);
        }
    }

    @Override
    public void setChanged() {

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

}
