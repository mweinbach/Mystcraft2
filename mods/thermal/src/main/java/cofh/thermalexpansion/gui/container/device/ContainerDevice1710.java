package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.core.network.packet.server.ContainerConfigPacket;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.device.TileActivator;
import cofh.thermalexpansion.block.device.TileBreaker;
import cofh.thermalexpansion.block.device.TileDevice1710Base;
import cofh.thermalexpansion.init.TE1710Devices;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.7.10's {@code ContainerActivator} (nine slots in a 3x3 at (62, 17) and the charge slot at
 * (8, 53)) and the Terrain Smasher's {@code ContainerTEBase} (player inventory only, plus the port's augment slots),
 * with the player inventory at (8, 84). Activator setting buttons send their action through it, so the server applies
 * them only for players allowed to change the device.
 */
public class ContainerDevice1710 extends TileCoFHContainer {

    public final TileDevice1710Base tile;
    private int pendingAction;

    public ContainerDevice1710(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TE1710Devices.DEVICE_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileDevice1710Base) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(tile.getItemInv());
        if (tile instanceof TileActivator) {
            for (int i = 0; i < 3; ++i) {
                for (int j = 0; j < 3; ++j) {
                    addSlot(new SlotCoFH(tileInv, j + i * 3, 62 + j * 18, 17 + i * 18));
                }
            }
            addSlot(new SlotCoFH(tileInv, TileActivator.SLOTS, 8, 53));
        }
        if (tile instanceof TileBreaker) {
            bindAugmentSlots(tileInv, tile.invSize() - tile.augSize(), tile.augSize());
        }
        bindPlayerInventory(inventory);
    }

    /** Client: sends one Activator setting change (0 click, 1 sneak, 2 slot order, 3 angle). */
    public void sendAction(int action) {

        pendingAction = action;
        ContainerConfigPacket.sendToServer(this);
    }

    @Override
    public FriendlyByteBuf getConfigPacket(FriendlyByteBuf buffer) {

        buffer.writeByte(pendingAction);
        return buffer;
    }

    @Override
    public void handleConfigPacket(FriendlyByteBuf buffer) {

        int action = buffer.readByte();
        if (tile instanceof TileActivator activator && player instanceof ServerPlayer && activator.canPlayerChange(player)) {
            activator.handleAction(action);
        }
    }

}
