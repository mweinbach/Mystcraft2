package cofh.core.mixin.client;

import cofh.lib.client.fluid.FluidClientHooks;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Vector3f;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's fluid fog hooks for CoFH fluids: {@code ForgeHooksClient.getFogColor} at the end of {@code setupColor}
 * (resetting the clear color), and {@code ForgeHooksClient.onFogRender} at the end of {@code setupFog}. Both only change the
 * values vanilla hands to {@code RenderSystem}, so renderers that read the shader fog (Sodium) see them.
 */
@Mixin (FogRenderer.class)
public abstract class FogRendererMixin {

    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    // Forge's hook runs before the final clearColor reads the fog color. An inject at that call would run after
    // the arguments are loaded, so the color is changed at the end and the clear color set again.
    @Inject (method = "setupColor", at = @At ("TAIL"))
    private static void cofh_core$fluidFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, CallbackInfo ci) {

        Vector3f color = FluidClientHooks.modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount, fogRed, fogGreen, fogBlue);
        if (color.x() != fogRed || color.y() != fogGreen || color.z() != fogBlue) {
            fogRed = color.x();
            fogGreen = color.y();
            fogBlue = color.z();
            RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
        }
    }

    @Inject (method = "setupFog", at = @At ("TAIL"))
    private static void cofh_core$fluidFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, boolean thickFog, float partialTick, CallbackInfo ci) {

        FluidClientHooks.modifyFogRender(camera, mode, renderDistance, partialTick);
    }

}
