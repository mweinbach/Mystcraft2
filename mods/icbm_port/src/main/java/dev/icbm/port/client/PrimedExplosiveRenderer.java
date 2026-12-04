package dev.icbm.port.client;

import dev.icbm.port.entity.PrimedExplosiveEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3f;

/** Original fuse presentation: physical block, accelerating pulse and a final white flash. */
@Environment(EnvType.CLIENT)
public final class PrimedExplosiveRenderer extends EntityRenderer<PrimedExplosiveEntity> {
  private final ItemRenderer items;

  public PrimedExplosiveRenderer(EntityRendererFactory.Context context) {
    super(context);
    items = context.getItemRenderer();
    shadowRadius = .45F;
  }

  @Override
  public void render(
      PrimedExplosiveEntity entity,
      float yaw,
      float delta,
      MatrixStack matrices,
      VertexConsumerProvider vertices,
      int light) {
    float fuse = Math.max(0, entity.getFuse() - delta);
    float danger = 1 - MathHelper.clamp(fuse / 30F, 0, 1);
    float age = entity.age + delta;
    float swell = MathHelper.clamp(1 - fuse / 10F, 0, 1);
    // Integrating the increasing pulse rate keeps the phase continuous. Key it to
    // the synchronized countdown so late viewers see the same final white peak.
    float phase = fuse * .28F + 6 * (1 - danger * danger);
    float pulse = .5F + .5F * MathHelper.cos(phase);
    float peak = pulse * pulse;
    float scale = .95F + swell * swell * .2F + danger * .04F * peak;
    float flash = Math.max((.23F + .25F * danger) * peak, swell * swell);
    // Light the model in dark rooms without placing a light source in the world.
    int glow = Math.round(5 + 10 * Math.max(peak, swell));
    int lit =
        LightmapTextureManager.pack(
            Math.max(glow, LightmapTextureManager.getBlockLightCoordinates(light)),
            LightmapTextureManager.getSkyLightCoordinates(light));
    matrices.push();
    matrices.translate(0, .49, 0);
    matrices.scale(scale, scale, scale);
    matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(age * .6F));
    matrices.multiply(
        Vec3f.POSITIVE_Z.getDegreesQuaternion(MathHelper.sin(age * .7F) * danger * 3));
    int overlay = OverlayTexture.packUv(OverlayTexture.getU(flash), OverlayTexture.getV(false));
    items.renderItem(
        entity.getStack(),
        ModelTransformation.Mode.NONE,
        lit,
        overlay,
        matrices,
        vertices,
        entity.getId());
    matrices.pop();
    super.render(entity, yaw, delta, matrices, vertices, light);
  }

  @Override
  public Identifier getTexture(PrimedExplosiveEntity entity) {
    return SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE;
  }
}
