package cofh.thermaldynamics.render;

import cofh.thermaldynamics.render.model.Vertex5;
import cofh.thermaldynamics.util.vec.Vector3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Draws duct quads into a {@link VertexConsumer} from a block entity renderer (the entity vertex format: position,
 * colour, texture, overlay, light, normal).
 */
@Environment (EnvType.CLIENT)
public class VertexConsumerQuadSink implements QuadSink {

    private final PoseStack.Pose pose;
    private final VertexConsumer consumer;
    private final int light;
    private final int tint;

    public VertexConsumerQuadSink(PoseStack poseStack, VertexConsumer consumer, int light, int tint) {

        this.pose = poseStack.last();
        this.consumer = consumer;
        this.light = light;
        this.tint = tint;
    }

    @Override
    public void quad(Vertex5 v0, Vertex5 v1, Vertex5 v2, Vertex5 v3, double ox, double oy, double oz, TextureAtlasSprite sprite, int color, boolean translucent) {

        Vector3 normal = v1.vec.copy().subtract(v0.vec).crossProduct(v2.vec.copy().subtract(v0.vec)).normalize();
        if (normal.magSquared() == 0) {
            normal = v2.vec.copy().subtract(v0.vec).crossProduct(v3.vec.copy().subtract(v0.vec)).normalize();
        }
        int c = multiply(color, tint);
        vertex(v0, ox, oy, oz, sprite, c, normal);
        vertex(v1, ox, oy, oz, sprite, c, normal);
        vertex(v2, ox, oy, oz, sprite, c, normal);
        vertex(v3, ox, oy, oz, sprite, c, normal);
    }

    private void vertex(Vertex5 v, double ox, double oy, double oz, TextureAtlasSprite sprite, int color, Vector3 normal) {

        Matrix4f matrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        consumer.vertex(matrix, (float) (v.vec.x + ox), (float) (v.vec.y + oy), (float) (v.vec.z + oz))
                .color((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, (color >>> 24) & 0xFF)
                .uv(sprite.getU(v.uv.u * 16), sprite.getV(v.uv.v * 16))
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normalMatrix, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();
    }

    static int multiply(int a, int b) {

        int alpha = ((a >>> 24) * (b >>> 24)) / 255;
        int red = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF)) / 255;
        int green = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF)) / 255;
        int blue = ((a & 0xFF) * (b & 0xFF)) / 255;
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

}
