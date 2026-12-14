package cofh.core.mixin.client;

import cofh.core.event.CoreClientEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the first-person hands of a truly invisible player (Forge: RenderHandEvent).
 */
@Mixin (ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

    @Inject (method = "renderHandsWithItems", at = @At ("HEAD"), cancellable = true)
    private void cofh$trueInvisibility(float partialTick, PoseStack poseStack, MultiBufferSource.BufferSource buffers, LocalPlayer player, int light, CallbackInfo ci) {

        if (CoreClientEvents.isTrulyInvisible(player)) {
            ci.cancel();
        }
    }

}
