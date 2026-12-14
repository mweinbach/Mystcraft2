package cofh.core.mixin;

import cofh.lib.api.block.IFlammableBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Calls {@link IFlammableBlock#onCaughtFire} when spreading fire burns a block, as Forge's {@code FireBlock} does.
 */
@Mixin (FireBlock.class)
public abstract class FireBlockMixin {

    @WrapOperation (method = "checkBurnOut", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"))
    private Block cofh_core$catchFire(BlockState state, Operation<Block> original, @Local (argsOnly = true) Level level, @Local (argsOnly = true) BlockPos pos) {

        Block block = original.call(state);
        if (block instanceof IFlammableBlock flammable && !(block instanceof TntBlock)) {
            flammable.onCaughtFire(state, level, pos, null, null);
        }
        return block;
    }

    @WrapOperation (method = "checkBurnOut", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/TntBlock;explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void cofh_core$explode(Level level, BlockPos pos, Operation<Void> original, @Local BlockState state) {

        if (state.getBlock() instanceof IFlammableBlock flammable) {
            flammable.onCaughtFire(state, level, pos, null, null);
        } else {
            original.call(level, pos);
        }
    }

}
