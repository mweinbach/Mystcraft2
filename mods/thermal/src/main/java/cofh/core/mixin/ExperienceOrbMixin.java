package cofh.core.mixin;

import cofh.core.event.CoreCommonEvents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Improved Mending and XP storage, where Forge fired PlayerXpEvent.PickupXp.
 */
@Mixin (ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    @Inject (method = "playerTouch", at = @At ("HEAD"), cancellable = true)
    private void cofh$pickupXp(Player player, CallbackInfo ci) {

        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        if (!orb.level.isClientSide && player.takeXpDelay == 0 && CoreCommonEvents.onPickupXp(player, orb)) {
            ci.cancel();
        }
    }

}
