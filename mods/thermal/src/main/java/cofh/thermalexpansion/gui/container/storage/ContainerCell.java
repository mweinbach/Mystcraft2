package cofh.thermalexpansion.gui.container.storage;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.init.TECells;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12's {@code ContainerTileAugmentable} as used by the Energy Cell: only the player inventory (cells have no slots).
 */
public class ContainerCell extends TileCoFHContainer {

    public final TileCell tile;

    public ContainerCell(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TECells.CELL_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileCell) world.getBlockEntity(pos);
        bindPlayerInventory(inventory);
    }

}
