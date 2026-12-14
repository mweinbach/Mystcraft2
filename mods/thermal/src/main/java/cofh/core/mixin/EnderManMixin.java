package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enderference stops endermen from teleporting (Forge's EntityTeleportEvent.EnderEntity).
 */
@Mixin (EnderMan.class)
public abstract class EnderManMixin {

    @Inject (method = "teleport(DDD)Z", at = @At ("HEAD"), cancellable = true)
    private void cofh$enderference(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {

        if (!EffectEvents.canTeleport((EnderMan) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

}
