package cofh.redstonearsenal.mixin;

import cofh.redstonearsenal.event.RSAEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's {@code PlayerEvent.BreakSpeed}, which carries the block position; an empowered Flux Sickle does not
 * break immature crops.
 */
@Mixin (BlockBehaviour.class)
public abstract class BlockBehaviourMixin {

    @ModifyExpressionValue (method = "getDestroyProgress", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private float redstone_arsenal$breakSpeed(float speed, BlockState state, Player player, BlockGetter level, BlockPos pos) {

        return RSAEvents.handleBreakSpeedEvent(player, state, pos, speed);
    }

}
