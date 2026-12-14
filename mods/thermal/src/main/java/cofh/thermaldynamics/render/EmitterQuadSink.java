package cofh.thermaldynamics.render;

import cofh.thermaldynamics.render.model.Vertex5;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Emits duct quads into a Fabric renderer {@link QuadEmitter}. Opaque parts use the block's cutout layer; the
 * translucent fills of 1.12's second render pass use a translucent material.
 */
@Environment (EnvType.CLIENT)
public class EmitterQuadSink implements QuadSink {

    private static RenderMaterial cutout;
    private static RenderMaterial translucent;

    private final QuadEmitter emitter;

    public EmitterQuadSink(QuadEmitter emitter) {

        this.emitter = emitter;
        if (cutout == null) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer != null) {
                cutout = renderer.materialFinder().blendMode(0, BlendMode.CUTOUT).disableAo(0, true).find();
                translucent = renderer.materialFinder().blendMode(0, BlendMode.TRANSLUCENT).disableAo(0, true).find();
            }
        }
    }

    @Override
    public void quad(Vertex5 v0, Vertex5 v1, Vertex5 v2, Vertex5 v3, double ox, double oy, double oz, TextureAtlasSprite sprite, int color, boolean isTranslucent) {

        vertex(0, v0, ox, oy, oz, sprite, color);
        vertex(1, v1, ox, oy, oz, sprite, color);
        vertex(2, v2, ox, oy, oz, sprite, color);
        vertex(3, v3, ox, oy, oz, sprite, color);
        if (cutout != null) {
            emitter.material(isTranslucent ? translucent : cutout);
        }
        emitter.cullFace(null);
        emitter.nominalFace(null);
        emitter.emit();
    }

    private void vertex(int i, Vertex5 v, double ox, double oy, double oz, TextureAtlasSprite sprite, int color) {

        emitter.pos(i, (float) (v.vec.x + ox), (float) (v.vec.y + oy), (float) (v.vec.z + oz));
        emitter.sprite(i, 0, sprite.getU(v.uv.u * 16), sprite.getV(v.uv.v * 16));
        emitter.spriteColor(i, 0, color);
    }

}
