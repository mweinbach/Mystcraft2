package cofh.core.mixin.client;

import cofh.lib.client.fluid.FluidClientHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's fluid screen overlay ({@code IClientFluidTypeExtensions.renderOverlay}) for CoFH fluids, drawn where vanilla
 * draws the water overlay: after it and before the fire overlay, for players who are not spectating.
 */
@Mixin (ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {

    @Inject (method = "renderScreenEffect", at = @At (value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
    private static void cofh_core$fluidOverlay(Minecraft mc, PoseStack poseStack, CallbackInfo ci) {

        FluidClientHooks.renderFluidOverlay(mc, poseStack);
    }

}
