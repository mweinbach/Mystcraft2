package cofh.core.mixin;

import cofh.lib.api.block.IFlammableBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge routes every TNT ignition through {@code onCaughtFire}, so subclasses such as CoFH's explosive blocks prime
 * their own entity instead of vanilla TNT.
 */
@Mixin (TntBlock.class)
public abstract class TntBlockMixin {

    @WrapOperation (method = {"onPlace", "neighborChanged", "playerWillDestroy"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/TntBlock;explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void cofh_core$explode(Level level, BlockPos pos, Operation<Void> original, @Local (argsOnly = true) BlockState state) {

        if (this instanceof IFlammableBlock flammable) {
            flammable.onCaughtFire(state, level, pos, null, null);
        } else {
            original.call(level, pos);
        }
    }

    @WrapOperation (method = {"use", "onProjectileHit"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/TntBlock;explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void cofh_core$explodeBy(Level level, BlockPos pos, LivingEntity igniter, Operation<Void> original, @Local (argsOnly = true) BlockState state) {

        if (this instanceof IFlammableBlock flammable) {
            flammable.onCaughtFire(state, level, pos, null, igniter);
        } else {
            original.call(level, pos, igniter);
        }
    }

}
