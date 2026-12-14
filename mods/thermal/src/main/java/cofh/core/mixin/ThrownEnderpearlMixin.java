package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Enderference stops ender pearl teleports (Forge's EntityTeleportEvent.EnderPearl): the player is treated like a
 * sleeping one, which vanilla already skips, so no teleport, fall damage or endermite happens.
 */
@Mixin (ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {

    @WrapOperation (method = "onHit", at = @At (value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSleeping()Z"))
    private boolean cofh$enderference(ServerPlayer player, Operation<Boolean> original) {

        return original.call(player) || !EffectEvents.canTeleport(player);
    }

}
