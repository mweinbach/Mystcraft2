package cofh.core.mixin;

import cofh.core.event.CoreCommonEvents;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Improved Feather Falling stops farmland trampling (Forge's BlockEvent.FarmlandTrampleEvent).
 */
@Mixin (FarmBlock.class)
public abstract class FarmBlockMixin {

    @WrapWithCondition (method = "fallOn", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/FarmBlock;turnToDirt(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private boolean cofh$trample(BlockState state, Level level, BlockPos pos, Level fallLevel, BlockState fallState, BlockPos fallPos, Entity entity, float distance) {

        return CoreCommonEvents.canTrampleFarmland(entity);
    }

}
