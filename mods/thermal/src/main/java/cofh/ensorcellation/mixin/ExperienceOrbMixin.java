package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.CommonEvents;
import cofh.ensorcellation.event.PreservationEvents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Curse of Foolishness and Preservation, where Forge fired PlayerXpEvent.PickupXp. The lower priority applies this
 * mixin first, so these run before CoFH Core's pickup handler (Improved Mending), as upstream's HIGHEST and NORMAL
 * listeners did ({@code curseOfFoolishnessBlocksExperience} checks the order).
 */
@Mixin (value = ExperienceOrb.class, priority = 900)
public abstract class ExperienceOrbMixin {

    @Inject (method = "playerTouch", at = @At ("HEAD"), cancellable = true)
    private void ensorcellation$pickupXp(Player player, CallbackInfo ci) {

        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        if (!orb.level.isClientSide && player.takeXpDelay == 0 && (CommonEvents.handlePickupXpEvent(player, orb) || PreservationEvents.handlePickupXpEvent(player, orb))) {
            ci.cancel();
        }
    }

}
