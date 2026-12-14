/*
 * Mekanism 1.19.2 port - Fabric client mixins.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ports.mekanism.fabric.client.MekanismClientEvents;
import ports.mekanism.fabric.client.MekanismClientEvents.FogColorContext;
import ports.mekanism.fabric.client.MekanismClientEvents.FogContext;

/**
 * Fires Mekanism's fog hooks after vanilla has computed the color and the distances. Changed distances apply only when
 * a listener cancels, as upstream's Forge event did.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {

    @Shadow
    private static float fogRed;

    @Shadow
    private static float fogGreen;

    @Shadow
    private static float fogBlue;

    // Powder snow clears the color and then falls through; the hook fires only at the final clear.
    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clearColor(FFFF)V", ordinal = 1))
    private static void mekanism$fogColor(float red, float green, float blue, float alpha, Operation<Void> original, @Local(argsOnly = true) Camera camera) {
        FogColorContext context = new FogColorContext(camera, red, green, blue);
        MekanismClientEvents.FOG_COLOR.invoker().onFogColor(context);
        fogRed = context.getRed();
        fogGreen = context.getGreen();
        fogBlue = context.getBlue();
        original.call(fogRed, fogGreen, fogBlue, alpha);
    }

    @Inject(method = "setupFog", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
          target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogShape(Lcom/mojang/blaze3d/shaders/FogShape;)V"))
    private static void mekanism$fogDistance(Camera camera, FogRenderer.FogMode mode, float renderDistance, boolean thickFog, float partialTick,
          CallbackInfo ci, @Local FogRenderer.FogData fogData) {
        FogType type = camera.getFluidInCamera();
        FogContext context = new FogContext(mode, type, camera, fogData.start, fogData.end, fogData.shape);
        MekanismClientEvents.RENDER_FOG.invoker().onRenderFog(context);
        if (context.isCanceled()) {
            RenderSystem.setShaderFogStart(context.getNearPlaneDistance());
            RenderSystem.setShaderFogEnd(context.getFarPlaneDistance());
            RenderSystem.setShaderFogShape(context.getFogShape());
        }
    }
}
