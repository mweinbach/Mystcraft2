package cofh.core.mixin.client;

import cofh.lib.client.fluid.FluidClientHooks;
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
 * Forge's fluid fog hooks for CoFH fluids: {@code ForgeHooksClient.getFogColor} before the final clear color of
 * {@code setupColor}, and {@code ForgeHooksClient.onFogRender} at the end of {@code setupFog}. Both only change the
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

    // Ordinal 1: vanilla also clears early for powder snow; Forge's hook sits before the last call.
    @Inject (method = "setupColor", at = @At (value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clearColor(FFFF)V", ordinal = 1))
    private static void cofh_core$fluidFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, CallbackInfo ci) {

        Vector3f color = FluidClientHooks.modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount, fogRed, fogGreen, fogBlue);
        fogRed = color.x();
        fogGreen = color.y();
        fogBlue = color.z();
    }

    @Inject (method = "setupFog", at = @At ("TAIL"))
    private static void cofh_core$fluidFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, boolean thickFog, float partialTick, CallbackInfo ci) {

        FluidClientHooks.modifyFogRender(camera, mode, renderDistance, partialTick);
    }

}
