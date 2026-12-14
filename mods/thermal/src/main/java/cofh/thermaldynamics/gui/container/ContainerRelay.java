package cofh.thermaldynamics.gui.container;

import cofh.thermaldynamics.duct.GridStructural;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.gui.TDContainers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Menu of the Redstone Relay (1.12's {@code ContainerRelay}): no slots, only the relay's and its channel's redstone
 * levels, synced as data slots 0 (grid) and 1 (relay) like 1.12's window properties.
 */
public class ContainerRelay extends ContainerAttachmentBase {

    @Nullable
    public final Relay relay;
    private final DataSlot gridPower = DataSlot.standalone();
    private final DataSlot relayPower = DataSlot.standalone();

    public ContainerRelay(int windowId, Inventory inventory, @Nullable Relay relay) {

        super(TDContainers.RELAY, windowId, inventory, relay);
        this.relay = relay;
        addDataSlot(gridPower);
        addDataSlot(relayPower);

        if (relay != null && !inventory.player.level.isClientSide) {
            updatePower();
        }
    }

    public static ContainerRelay fromNetwork(int windowId, Inventory inventory, FriendlyByteBuf buffer) {

        return new ContainerRelay(windowId, inventory, readAttachment(inventory.player.level, buffer) instanceof Relay relay ? relay : null);
    }

    public static void writeOpeningData(FriendlyByteBuf buffer, Relay relay) {

        writeAttachment(buffer, relay);
    }

    public int getGridPower() {

        return gridPower.get();
    }

    public int getRelayPower() {

        return relayPower.get();
    }

    private void updatePower() {

        if (relay == null) {
            return;
        }
        relayPower.set(relay.getPowerLevel());

        GridStructural grid = relay.structureUnit == null ? null : relay.structureUnit.getGrid();
        if (grid != null && grid.rs != null) {
            if (grid.rs.nextRedstoneLevel[relay.color] == -128) {
                gridPower.set(grid.rs.redstoneLevels[relay.color]);
            } else {
                gridPower.set(grid.rs.nextRedstoneLevel[relay.color]);
            }
        } else {
            gridPower.set(0);
        }
    }

    @Override
    public void broadcastChanges() {

        updatePower();
        super.broadcastChanges();
    }

    @Override
    protected int getMergeableSlotCount() {

        return 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {

        return ItemStack.EMPTY;
    }

}
