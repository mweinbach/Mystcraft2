package cofh.core.mixin;

import cofh.core.event.AreaEffectEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's {@code PlayerEvent.BreakSpeed} for area tools. Vanilla's dig speed has no block position, so this
 * wraps it where the destroy progress is worked out.
 */
@Mixin (BlockBehaviour.class)
public abstract class BlockBehaviourMixin {

    @ModifyExpressionValue (method = "getDestroyProgress", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private float cofh$areaEffectBreakSpeed(float speed, @Local (argsOnly = true) BlockState state, @Local (argsOnly = true) Player player, @Local (argsOnly = true) BlockGetter level, @Local (argsOnly = true) BlockPos pos) {

        return AreaEffectEvents.handleBreakSpeedEvent(player, state, level, pos, speed);
    }

}
