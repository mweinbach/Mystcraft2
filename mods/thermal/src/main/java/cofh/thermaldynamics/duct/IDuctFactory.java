package cofh.thermaldynamics.duct;

import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public interface IDuctFactory {

    TileGrid createTileEntity(Duct duct, BlockPos pos, BlockState state);

}
