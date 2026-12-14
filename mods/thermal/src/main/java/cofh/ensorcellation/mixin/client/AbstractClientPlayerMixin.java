package cofh.ensorcellation.mixin.client;

import cofh.ensorcellation.event.ShieldEnchClientEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Phalanx's field of view, where Forge fired ComputeFovModifierEvent (the final FOV modifier).
 */
@Mixin (AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @ModifyExpressionValue (method = "getFieldOfViewModifier", at = @At (value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
    private float ensorcellation$fov(float fovModifier) {

        return ShieldEnchClientEvents.handleFOVUpdateEvent((AbstractClientPlayer) (Object) this, fovModifier);
    }

}
