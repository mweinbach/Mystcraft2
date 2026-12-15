package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12's {@code ContainerTileAugmentable} as used by the Thermal Mediator: only the player inventory.
 */
public class ContainerHeatSink extends TileCoFHContainer {

    public final TileHeatSink tile;

    public ContainerHeatSink(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEDevices.HEAT_SINK_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileHeatSink) world.getBlockEntity(pos);
        bindPlayerInventory(inventory);
    }

}
