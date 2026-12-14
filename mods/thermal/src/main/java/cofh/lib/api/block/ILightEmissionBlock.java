package cofh.lib.api.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block whose light level depends on its position (usually its block entity), not only its state. Fabric replacement
 * for Forge's position-aware {@code getLightEmission}; {@code BlockLightEngineMixin} applies it. Block entities whose light
 * changes must call {@code level.getLightEngine().checkBlock(pos)}.
 */
public interface ILightEmissionBlock {

    int getLightEmission(BlockState state, BlockGetter level, BlockPos pos);

}
