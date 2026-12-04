package dev.icbm.port.mixin;

import dev.icbm.port.client.BlastCameraShake;
import dev.icbm.port.client.BlastEffectsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
  @Unique private static final boolean icbm$shakeEnabled =
      Boolean.parseBoolean(System.getProperty("icbm_port.cameraShake", "true"));

  // The current camera position is now available, including third-person offsets. Rotate only
  // the world view before vanilla builds the frustum. The player's look and picking stay intact.
  @Inject(
      method = "renderWorld",
      at = @At(
          value = "INVOKE",
          target = "Lnet/minecraft/client/render/Camera;update(Lnet/minecraft/world/BlockView;"
              + "Lnet/minecraft/entity/Entity;ZZF)V",
          shift = At.Shift.AFTER))
  private void icbm$shakeWorld(
      float tickDelta, long limitTime, MatrixStack matrices, CallbackInfo info) {
    if (!icbm$shakeEnabled) return;
    MinecraftClient client = MinecraftClient.getInstance();
    double scale = client.options.getDistortionEffectScale().getValue();
    if (client.world == null || scale <= 0) return;
    var shake = new BlastCameraShake();
    BlastEffectsClient.sampleCameraShake(
        client.world, client.gameRenderer.getCamera().getPos(), tickDelta, shake);
    var angles = shake.angles(scale);
    if (angles == BlastCameraShake.Angles.STILL) return;
    matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(angles.roll()));
    matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(angles.pitch()));
    matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(angles.yaw()));
  }
}
