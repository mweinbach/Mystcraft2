/*
 * Mekanism 1.19.2 port - Fabric client mixins.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ports.mekanism.fabric.client.MekanismClientEvents;
import ports.mekanism.fabric.client.MekanismHudOverlays;

/**
 * Draws Mekanism's two HUD overlays where upstream registered them (above the hotbar, and above the armor bar), and lets
 * the radial menu hide the crosshair.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
          target = "Lnet/minecraft/client/gui/Gui;renderHotbar(FLcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void mekanism$afterHotbar(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        MekanismHudOverlays.afterHotbar(poseStack, partialTick);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
          target = "Lnet/minecraft/client/gui/Gui;renderPlayerHealth(Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void mekanism$afterHealth(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        MekanismHudOverlays.afterPlayerHealth(poseStack, partialTick);
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void mekanism$hideCrosshair(PoseStack poseStack, CallbackInfo ci) {
        if (MekanismClientEvents.HIDE_CROSSHAIR.invoker().shouldHide()) {
            ci.cancel();
        }
    }
}
