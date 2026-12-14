package cofh.thermaldynamics.gui.container;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import cofh.thermaldynamics.gui.TDContainers;
import cofh.thermaldynamics.gui.slot.SlotIcon;
import cofh.lib.inventory.container.slot.SlotFalseCopy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * The Viaduct naming menu (1.12's {@code ContainerTransportConfig}): the player inventory and the icon ghost slot;
 * the name is typed in the screen and sent as a duct information packet.
 */
public class ContainerTransportConfig extends ContainerCoFH {

    @Nullable
    public final DuctUnitTransport transportDuct;
    public final Slot iconSlot;

    public ContainerTransportConfig(int windowId, Inventory inventory, @Nullable DuctUnitTransport transportDuct) {

        super(TDContainers.TRANSPORT_CONFIG, windowId, inventory, inventory.player);
        this.transportDuct = transportDuct;
        this.allowSwap = false;

        bindPlayerInventory(inventory);
        iconSlot = addSlot(transportDuct == null ? new SlotFalseCopy(new SimpleContainer(1), 0, 8, 15) : new SlotIcon(8, 15, transportDuct));
    }

    public static ContainerTransportConfig fromNetwork(int windowId, Inventory inventory, FriendlyByteBuf buffer) {

        return new ContainerTransportConfig(windowId, inventory, ContainerTransport.readDuct(inventory.player.level, buffer));
    }

    @Override
    protected int getPlayerInventoryVerticalOffset() {

        return 53;
    }

    @Override
    public boolean stillValid(Player player) {

        return transportDuct != null && !transportDuct.parent.isRemoved() && transportDuct.parent.isUsable(player);
    }

    @Override
    protected int getMergeableSlotCount() {

        return 1;
    }

    /**
     * As 1.12: shift-clicking a player stack sets it as the icon unless it already is; shift-clicking the icon clears
     * it.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {

        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        int invFull = 36;

        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            if (index < invFull) {
                if (!iconSlot.hasItem()) {
                    iconSlot.set(stack.copy());
                }
            } else {
                slot.set(ItemStack.EMPTY);
            }
        }
        return ItemStack.EMPTY;
    }

}
