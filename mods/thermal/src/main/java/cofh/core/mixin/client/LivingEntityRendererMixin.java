package cofh.core.mixin.client;

import cofh.core.event.CoreClientEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips rendering of entities with True Invisibility (Forge: RenderLivingEvent.Pre).
 */
@Mixin (LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject (method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At ("HEAD"), cancellable = true)
    private void cofh$trueInvisibility(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {

        if (CoreClientEvents.isTrulyInvisible(entity)) {
            ci.cancel();
        }
    }

}
