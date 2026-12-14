package cofh.thermaldynamics.render;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.util.vec.Cuboid6;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders covers: the covering block's model clipped to a 1/16 slab on one side of the duct, with a hole where the
 * duct or its attachment passes through (1.12's {@code CoverRenderer} and {@code CoverHoleRender}). Each model quad is
 * clipped to the slab (or to the four slabs around the hole) and its UVs re-interpolated, so side faces show a thin
 * strip of their texture rather than a squashed one.
 */
@Environment (EnvType.CLIENT)
public final class CoverRenderer {

    static final float HOLE_MIN = 5 / 16F;
    static final float HOLE_MAX = 11 / 16F;

    private CoverRenderer() {

    }

    public static void render(RenderContext context, Cover cover, DuctRenderData data, BlockAndTintGetter world, BlockPos pos) {

        BlockState state = cover.state;
        if (state == null || state.isAir()) {
            return;
        }
        int side = cover.side;
        Cuboid6 bounds = Cover.bounds[side];
        float[] min = {(float) bounds.min.x, (float) bounds.min.y, (float) bounds.min.z};
        float[] max = {(float) bounds.max.x, (float) bounds.max.y, (float) bounds.max.z};

        boolean hole = data.attachments[side] != null || BlockDuct.ConnectionType.values()[data.connections[side]].renderDuct();
        float[][][] boxes;
        if (hole) {
            int axis = side >> 1;
            int a = (axis + 1) % 3;
            int b = (axis + 2) % 3;
            float[][] rects = {{0, HOLE_MIN, 0, 1}, {HOLE_MAX, 1, 0, 1}, {HOLE_MIN, HOLE_MAX, 0, HOLE_MIN}, {HOLE_MIN, HOLE_MAX, HOLE_MAX, 1}};
            boxes = new float[4][][];
            for (int i = 0; i < 4; i++) {
                float[] bmin = min.clone();
                float[] bmax = max.clone();
                bmin[a] = rects[i][0];
                bmax[a] = rects[i][1];
                bmin[b] = rects[i][2];
                bmax[b] = rects[i][3];
                boxes[i] = new float[][]{bmin, bmax};
            }
        } else {
            boxes = new float[][][]{{min, max}};
        }
        emitCover(context.getEmitter(), state, boxes, world, pos);
    }

    /** 1.12's {@code RenderItemCover}: the cover of {@code state} on the north side of an empty duct space. */
    public static void renderItem(QuadEmitter emitter, BlockState state) {

        Cuboid6 bounds = Cover.bounds[Direction.NORTH.ordinal()];
        float[] min = {(float) bounds.min.x, (float) bounds.min.y, (float) bounds.min.z};
        float[] max = {(float) bounds.max.x, (float) bounds.max.y, (float) bounds.max.z};
        emitCover(emitter, state, new float[][][]{{min, max}}, null, null);
    }

    private static void emitCover(QuadEmitter emitter, BlockState state, float[][][] boxes, @javax.annotation.Nullable BlockAndTintGetter world, @javax.annotation.Nullable BlockPos pos) {

        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        RenderMaterial material = RendererAccess.INSTANCE.getRenderer() == null ? null : RendererAccess.INSTANCE.getRenderer().materialFinder()
                .blendMode(0, BlendMode.fromRenderLayer(ItemBlockRenderTypes.getChunkRenderType(state))).find();
        RandomSource random = RandomSource.create(42L);
        for (int d = 0; d <= 6; d++) {
            Direction face = d < 6 ? Direction.from3DDataValue(d) : null;
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, face, random)) {
                int color = -1;
                if (quad.isTinted()) {
                    color = Minecraft.getInstance().getBlockColors().getColor(state, world, pos, quad.getTintIndex()) | 0xFF000000;
                }
                for (float[][] box : boxes) {
                    emitClipped(emitter, quad, material, box[0], box[1], color);
                }
            }
        }
    }

    private static void emitClipped(QuadEmitter emitter, BakedQuad quad, RenderMaterial material, float[] bmin, float[] bmax, int color) {

        emitter.fromVanilla(quad, material, null);
        float[][] p = new float[4][3];
        float[][] uv = new float[4][2];
        float[] qmin = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] qmax = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int i = 0; i < 4; i++) {
            p[i][0] = emitter.x(i);
            p[i][1] = emitter.y(i);
            p[i][2] = emitter.z(i);
            uv[i][0] = emitter.spriteU(i, 0);
            uv[i][1] = emitter.spriteV(i, 0);
            for (int k = 0; k < 3; k++) {
                qmin[k] = Math.min(qmin[k], p[i][k]);
                qmax[k] = Math.max(qmax[k], p[i][k]);
            }
        }
        int normal = -1;
        for (int k = 0; k < 3; k++) {
            if (qmax[k] - qmin[k] < 1.0E-4F) {
                normal = k;
                break;
            }
        }
        if (normal < 0) {
            // Not axis-aligned: squash it into the box.
            for (int i = 0; i < 4; i++) {
                for (int k = 0; k < 3; k++) {
                    p[i][k] = bmin[k] + p[i][k] * (bmax[k] - bmin[k]);
                }
                emitter.pos(i, p[i][0], p[i][1], p[i][2]);
            }
        } else {
            int a = (normal + 1) % 3;
            int b = (normal + 2) % 3;
            float amin = Math.max(qmin[a], bmin[a]);
            float amax = Math.min(qmax[a], bmax[a]);
            float bmn = Math.max(qmin[b], bmin[b]);
            float bmx = Math.min(qmax[b], bmax[b]);
            if (amin >= amax || bmn >= bmx) {
                return;
            }
            // UVs at the quad's four corners, indexed [high a][high b].
            float[][][] corner = new float[2][2][];
            for (int i = 0; i < 4; i++) {
                int ia = p[i][a] - qmin[a] > (qmax[a] - qmin[a]) / 2 ? 1 : 0;
                int ib = p[i][b] - qmin[b] > (qmax[b] - qmin[b]) / 2 ? 1 : 0;
                corner[ia][ib] = uv[i];
            }
            float n = Math.max(bmin[normal], Math.min(bmax[normal], qmin[normal]));
            for (int i = 0; i < 4; i++) {
                int ia = p[i][a] - qmin[a] > (qmax[a] - qmin[a]) / 2 ? 1 : 0;
                int ib = p[i][b] - qmin[b] > (qmax[b] - qmin[b]) / 2 ? 1 : 0;
                float na = ia == 1 ? amax : amin;
                float nb = ib == 1 ? bmx : bmn;
                p[i][a] = na;
                p[i][b] = nb;
                p[i][normal] = n;
                emitter.pos(i, p[i][0], p[i][1], p[i][2]);
                if (corner[0][0] != null && corner[1][0] != null && corner[0][1] != null && corner[1][1] != null) {
                    float s = (na - qmin[a]) / (qmax[a] - qmin[a]);
                    float t = (nb - qmin[b]) / (qmax[b] - qmin[b]);
                    float u = lerp(lerp(corner[0][0][0], corner[1][0][0], s), lerp(corner[0][1][0], corner[1][1][0], s), t);
                    float v = lerp(lerp(corner[0][0][1], corner[1][0][1], s), lerp(corner[0][1][1], corner[1][1][1], s), t);
                    emitter.sprite(i, 0, u, v);
                }
            }
        }
        if (color != -1) {
            emitter.spriteColor(0, color, color, color, color);
        }
        emitter.colorIndex(-1);
        emitter.emit();
    }

    private static float lerp(float a, float b, float t) {

        return a + (b - a) * t;
    }

}
