package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
import cofh.thermalexpansion.block.plate.BlockPlate;
import cofh.thermalexpansion.block.plate.TilePlateBase;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Thermal Expansion 1.7.10's {@code RenderPlate}: a 1/16 thick plate against its mounting face. The top shows the
 * plate's fluid (Redstone for Redstone and Charge plates, Glowstone for Impulse and Excursion, Ender for
 * Translocation and Teleport; none for the frame) under the 1.7.10 frame texture with the arrow of the plate's
 * direction, laid out in the plate's own frame so the arrow matches where the plate acts. The bottom and edges use
 * {@code Plate_Bottom}.
 */
@Environment (EnvType.CLIENT)
public class PlateModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/te1710/plate/";
    private static final String[] TOPS = {"plate_top_down", "plate_top_up", "plate_top_north", "plate_top_south", "plate_top_west", "plate_top_east"};
    private static final float T = 1 / 16F;
    private static final int WHITE = 0xFFFFFFFF;

    private final BlockPlate.Type type;
    private final TextureAtlasSprite bottom;
    private final TextureAtlasSprite circle;
    private final TextureAtlasSprite[] tops = new TextureAtlasSprite[6];
    @Nullable
    private final TextureAtlasSprite fluid;

    public static void register(ResourceLocation id, BlockPlate.Type type) {

        LegacyModels.register(id, sprites(type), (sprites, transforms) -> new PlateModel(sprites, transforms, type));
    }

    @Nullable
    public static ResourceLocation fluidSprite(BlockPlate.Type type) {

        return switch (type) {
            case SIGNAL, CHARGE -> new ResourceLocation("thermal:block/fluids/redstone_still");
            case IMPULSE, EXCURSION -> new ResourceLocation("thermal:block/fluids/glowstone_still");
            case TRANSLOCATE, TELEPORT -> new ResourceLocation("thermal:block/fluids/ender_still");
            default -> null;
        };
    }

    public static ResourceLocation topSprite(int direction) {

        return new ResourceLocation(TEX + (direction >= 0 && direction < 6 ? TOPS[direction] : "plate_top_circle"));
    }

    public static List<ResourceLocation> sprites(BlockPlate.Type type) {

        List<ResourceLocation> list = new ArrayList<>();
        list.add(new ResourceLocation(TEX + "plate_bottom"));
        list.add(new ResourceLocation(TEX + "plate_top_circle"));
        for (String top : TOPS) {
            list.add(new ResourceLocation(TEX + top));
        }
        if (fluidSprite(type) != null) {
            list.add(fluidSprite(type));
        }
        return list;
    }

    public PlateModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, BlockPlate.Type type) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "plate_bottom")));
        this.type = type;
        bottom = sprites.apply(new ResourceLocation(TEX + "plate_bottom"));
        circle = sprites.apply(new ResourceLocation(TEX + "plate_top_circle"));
        for (int i = 0; i < 6; i++) {
            tops[i] = sprites.apply(new ResourceLocation(TEX + TOPS[i]));
        }
        ResourceLocation f = fluidSprite(type);
        fluid = f == null ? null : sprites.apply(f);
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        int alignment = 0;
        int direction = type.powered() ? 7 : 2;
        if (stack == null) {
            Integer a = data.get(TilePlateBase.ALIGNMENT);
            Integer d = data.get(TilePlateBase.DIRECTION);
            if (a == null || d == null) {
                return;
            }
            alignment = a;
            direction = d;
        }
        TextureAtlasSprite top = direction >= 0 && direction < 6 ? tops[direction] : circle;
        RenderMaterial cutout = cutout();
        // Top: fluid just below the frame texture, both mapped in the plate's own frame (u = x, v = z).
        if (fluid != null) {
            plane(emitter, alignment, T - 0.002F, fluid, cutout, true);
        }
        plane(emitter, alignment, T, top, cutout, true);
        // Bottom (against the mounting face).
        plane(emitter, alignment, 0, bottom, cutout, false);
        // Edges.
        edge(emitter, alignment, new float[][]{{0, 0, 0}, {1, 0, 0}, {1, T, 0}, {0, T, 0}}, 0, 0, -1);
        edge(emitter, alignment, new float[][]{{0, 0, 1}, {1, 0, 1}, {1, T, 1}, {0, T, 1}}, 0, 0, 1);
        edge(emitter, alignment, new float[][]{{0, 0, 0}, {0, 0, 1}, {0, T, 1}, {0, T, 0}}, -1, 0, 0);
        edge(emitter, alignment, new float[][]{{1, 0, 0}, {1, 0, 1}, {1, T, 1}, {1, T, 0}}, 1, 0, 0);
    }

    /** A full horizontal square of the plate's frame at height {@code y}, facing up (out of the wall) or down. */
    private void plane(QuadEmitter emitter, int alignment, float y, TextureAtlasSprite sprite, RenderMaterial material, boolean up) {

        float[][] local = {{0, y, 0}, {0, y, 1}, {1, y, 1}, {1, y, 0}};
        float[][] uv = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        quad(emitter, alignment, local, uv, 0, up ? 1 : -1, 0, sprite, material);
    }

    private void edge(QuadEmitter emitter, int alignment, float[][] local, int nx, int ny, int nz) {

        float[][] uv = new float[4][];
        for (int i = 0; i < 4; i++) {
            float along = nx != 0 ? local[i][2] : local[i][0];
            uv[i] = new float[]{along, 1 - local[i][1]};
        }
        quad(emitter, alignment, local, uv, nx, ny, nz, bottom, cutout());
    }

    /** Emits a quad given in the plate's own frame, turned to the plate's alignment, wound to face its normal. */
    private static void quad(QuadEmitter emitter, int alignment, float[][] local, float[][] uv, int nx, int ny, int nz, TextureAtlasSprite sprite, RenderMaterial material) {

        float[][] pos = new float[4][];
        for (int i = 0; i < 4; i++) {
            double[] p = TilePlateBase.fixPosition(alignment, local[i][0], local[i][1], local[i][2]);
            pos[i] = new float[]{(float) p[0], (float) p[1], (float) p[2]};
        }
        double[] n = TilePlateBase.fixVector(alignment, (double) nx, ny, nz);
        float ax = pos[1][0] - pos[0][0], ay = pos[1][1] - pos[0][1], az = pos[1][2] - pos[0][2];
        float bx = pos[2][0] - pos[0][0], by = pos[2][1] - pos[0][1], bz = pos[2][2] - pos[0][2];
        double cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;
        boolean flip = cx * n[0] + cy * n[1] + cz * n[2] < 0;
        for (int i = 0; i < 4; i++) {
            int j = flip ? 3 - i : i;
            emitter.pos(i, pos[j][0], pos[j][1], pos[j][2]);
            emitter.sprite(i, 0, uv[j][0], uv[j][1]);
        }
        emitter.spriteBake(0, sprite, MutableQuadView.BAKE_NORMALIZED);
        emitter.spriteColor(0, WHITE, WHITE, WHITE, WHITE);
        emitter.material(material);
        emitter.nominalFace(Direction.getNearest((float) n[0], (float) n[1], (float) n[2]));
        emitter.cullFace(null);
        emitter.emit();
    }

}
