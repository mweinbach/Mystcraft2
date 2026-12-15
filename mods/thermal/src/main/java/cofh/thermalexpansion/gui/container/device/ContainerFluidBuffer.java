package cofh.thermalexpansion.gui.container.device;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.thermalexpansion.block.device.TileFluidBuffer;
import cofh.thermalexpansion.init.TEDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.12's {@code ContainerTileAugmentable} as used by the Fluid Allocator: only the player inventory.
 */
public class ContainerFluidBuffer extends TileCoFHContainer {

    public final TileFluidBuffer tile;

    public ContainerFluidBuffer(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEDevices.FLUID_BUFFER_CONTAINER.get(), windowId, world, pos, inventory, player);
        this.tile = (TileFluidBuffer) world.getBlockEntity(pos);
        bindPlayerInventory(inventory);
    }

}
