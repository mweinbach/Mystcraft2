/*
 * Mekanism 1.19.2 port - Fabric client mixins.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ports.mekanism.fabric.client.MekanismClientEvents;

/**
 * Fires {@link MekanismClientEvents#MOUSE_SCROLL} for the in-game wheel (no screen open), before the hotbar moves.
 * Shift-scroll mode changes consume the scroll there.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z"), cancellable = true)
    private void mekanism$mouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (window != minecraft.getWindow().getWindow()) {
            return;
        }
        double delta = (Boolean.TRUE.equals(minecraft.options.discreteMouseScroll().get()) ? Math.signum(vertical) : vertical)
              * minecraft.options.mouseWheelSensitivity().get();
        if (MekanismClientEvents.MOUSE_SCROLL.invoker().onScroll(delta)) {
            ci.cancel();
        }
    }
}
