package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.inventory.container.slot.SlotCoFH;
import cofh.lib.inventory.wrapper.InvWrapperCoFH;
import cofh.thermalexpansion.block.device.TileItemBuffer;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12 {@code ContainerItemBuffer}: the nine buffer slots in a 3x3 grid at (62, 17).
 */
public class ContainerItemBuffer extends TileCoFHContainer {

    public final TileItemBuffer tile;

    public ContainerItemBuffer(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEDevices.ITEM_BUFFER_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileItemBuffer) world.getBlockEntity(pos);
        InvWrapperCoFH tileInv = new InvWrapperCoFH(this.tile.getItemInv());
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addSlot(new SlotCoFH(tileInv, j + i * 3, 62 + j * 18, 17 + i * 18));
            }
        }
        bindPlayerInventory(inventory);
    }

}
