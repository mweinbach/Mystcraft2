package cofh.thermalexpansion.gui.container.storage;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.thermalexpansion.block.storage.TileTank;
import cofh.thermalexpansion.init.TEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12's {@code ContainerTileAugmentable} as used by the Portable Tank: only the player inventory.
 */
public class ContainerTank extends TileCoFHContainer {

    public final TileTank tile;

    public ContainerTank(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEStorage.TANK_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileTank) world.getBlockEntity(pos);
        bindPlayerInventory(inventory);
    }

}
