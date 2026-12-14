/*
 * ProjectE 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin.client;

import moze_intel.projecte.events.PEClientEvents;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fires {@link PEClientEvents#COMPUTE_FOV} with the modifier vanilla computed, where Forge's {@code ComputeFovModifierEvent} was. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void projecte$fov(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(PEClientEvents.COMPUTE_FOV.invoker().modifyFov((AbstractClientPlayer) (Object) this, cir.getReturnValueF()));
    }
}
