package cofh.lib.api.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * A block that reacts to being set alight. Fabric replacement for Forge's {@code IForgeBlock#onCaughtFire}; fire spread
 * and the vanilla TNT ignition paths reach it through {@code FireBlockMixin} and {@code TntBlockMixin}.
 */
public interface IFlammableBlock {

    void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter);

    /**
     * What Forge's {@code onCaughtFire} does for any block: CoFH blocks handle it themselves and vanilla TNT primes.
     */
    static void catchFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {

        Block block = state.getBlock();
        if (block instanceof IFlammableBlock flammable) {
            flammable.onCaughtFire(state, level, pos, face, igniter);
        } else if (block instanceof TntBlock) {
            TntBlock.explode(level, pos, igniter);
        }
    }

}
