/*
 * Mekanism 1.19.2 port - Fabric client mixins.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ports.mekanism.fabric.client.MekanismClientEvents;

/**
 * Posts living-entity render events around the same method Forge patches. A canceled pre event skips the entity and
 * does not post the matching post event. Canceling returns before the return hook, so only a render that continues
 * is counted; a nested cancel cannot drop the outer post.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Unique
    private int mekanism$renderDepth;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
          at = @At("HEAD"))
    private void mekanism$renderLivingPre(LivingEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
          CallbackInfo ci) {
        MekanismClientEvents.RENDER_LIVING_PRE.invoker().onRenderLiving(entity, (LivingEntityRenderer<?, ?>) (Object) this);
        this.mekanism$renderDepth++;
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
          at = @At("RETURN"))
    private void mekanism$renderLivingPost(LivingEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
          CallbackInfo ci) {
        if (this.mekanism$renderDepth == 0) {
            return;
        }
        this.mekanism$renderDepth--;
        MekanismClientEvents.RENDER_LIVING_POST.invoker().onRenderLiving(entity, (LivingEntityRenderer<?, ?>) (Object) this);
    }

}
