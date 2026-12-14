package cofh.core.mixin;

import cofh.lib.api.block.ILightEmissionBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin (BlockLightEngine.class)
public abstract class BlockLightEngineMixin {

    @WrapOperation (method = "getLightEmission(J)I", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/BlockGetter;getLightEmission(Lnet/minecraft/core/BlockPos;)I"))
    private int cofh_core$positionalLight(BlockGetter level, BlockPos pos, Operation<Integer> original) {

        int light = original.call(level, pos);
        if (light < 15) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ILightEmissionBlock block) {
                light = Math.max(light, block.getLightEmission(state, level, pos));
            }
        }
        return light;
    }

}
