package cofh.thermaldynamics.render;

import cofh.thermaldynamics.render.model.CCModel;
import cofh.thermaldynamics.render.model.Vertex5;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Where duct geometry goes: a Fabric {@code QuadEmitter} for baked models, or a {@code VertexConsumer} for block entity
 * renderers. Replaces CCL's {@code CCRenderState} + {@code IconTransformation}: each {@link CCModel} quad's [0, 1]
 * texture coordinates are mapped onto the sprite.
 */
@Environment (EnvType.CLIENT)
public interface QuadSink {

    int WHITE = 0xFFFFFFFF;

    /**
     * One quad. Positions are offset by (ox, oy, oz) in block space.
     */
    void quad(Vertex5 v0, Vertex5 v1, Vertex5 v2, Vertex5 v3, double ox, double oy, double oz, TextureAtlasSprite sprite, int color, boolean translucent);

    default void render(CCModel model, double ox, double oy, double oz, TextureAtlasSprite sprite) {

        render(model, 0, model.verts.length, ox, oy, oz, sprite, WHITE, false);
    }

    default void render(CCModel model, int start, int end, double ox, double oy, double oz, TextureAtlasSprite sprite) {

        render(model, start, end, ox, oy, oz, sprite, WHITE, false);
    }

    default void render(CCModel model, double ox, double oy, double oz, TextureAtlasSprite sprite, int color, boolean translucent) {

        render(model, 0, model.verts.length, ox, oy, oz, sprite, color, translucent);
    }

    default void render(CCModel model, int start, int end, double ox, double oy, double oz, TextureAtlasSprite sprite, int color, boolean translucent) {

        if (sprite == null) {
            return;
        }
        Vertex5[] verts = model.verts;
        end = Math.min(end, verts.length);
        for (int i = start; i + 3 < end; i += 4) {
            if (verts[i] == null) {
                continue;
            }
            quad(verts[i], verts[i + 1], verts[i + 2], verts[i + 3], ox, oy, oz, sprite, color, translucent);
        }
    }

}
