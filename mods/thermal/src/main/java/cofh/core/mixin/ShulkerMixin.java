package cofh.core.mixin;

import cofh.core.event.EffectEvents;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enderference stops shulkers from teleporting (Forge's EntityTeleportEvent.EnderEntity).
 */
@Mixin (Shulker.class)
public abstract class ShulkerMixin {

    @Inject (method = "teleportSomewhere", at = @At ("HEAD"), cancellable = true)
    private void cofh$enderference(CallbackInfoReturnable<Boolean> cir) {

        if (!EffectEvents.canTeleport((Shulker) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

}
