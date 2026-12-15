package cofh.thermal.core.client.renderer.model;

import cofh.lib.api.upgrade.IUpgradeableItem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import cofh.lib.client.renderer.block.model.RetexturedBakedQuad;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Port: Thermal Expansion 1.12's level overlays on modern machine, dynamo and device models. 1.12 drew
 * {@code machine_overlay_<level>} (coloured corner brackets) over every face of a Hardened or better machine; the port
 * adds the same sprite as an extra quad on each face of the modern model (stretched over a dynamo's shorter faces).
 */
@Environment (EnvType.CLIENT)
public final class TierOverlays {

    public static final ResourceLocation[] LOCATIONS = new ResourceLocation[6];
    private static final TextureAtlasSprite[] SPRITES = new TextureAtlasSprite[6];
    private static final Map<BakedQuad, BakedQuad[]> CACHE = new IdentityHashMap<>();
    private static final Map<BakedQuad, BakedQuad[]> STRETCHED_CACHE = new IdentityHashMap<>();

    static {
        for (int i = 1; i <= 5; ++i) {
            LOCATIONS[i] = new ResourceLocation("thermalexpansion", "block/machine/machine_overlay_" + (i == 5 ? "c" : Integer.toString(i)));
        }
    }

    private TierOverlays() {

    }

    public static void stitch(TextureAtlas atlas) {

        CACHE.clear();
        STRETCHED_CACHE.clear();
        for (int i = 1; i <= 5; ++i) {
            SPRITES[i] = atlas.getSprite(LOCATIONS[i]);
        }
    }

    /** Overlay index of an item: its level (1-4), 5 when creative, 0 for Basic or items without levels. */
    public static int index(ItemStack stack) {

        if (stack.getItem() instanceof IUpgradeableItem item && item.hasLevels()) {
            return item.isItemCreative(stack) ? 5 : Math.max(0, Math.min(4, item.getItemLevel(stack)));
        }
        return 0;
    }

    /** The overlay quad for {@code base}: the overlay sprite on the same geometry (or stretched over the whole face). */
    public static BakedQuad quad(BakedQuad base, int index, boolean stretch) {

        Map<BakedQuad, BakedQuad[]> cache = stretch ? STRETCHED_CACHE : CACHE;
        BakedQuad[] quads = cache.computeIfAbsent(base, q -> new BakedQuad[6]);
        if (quads[index] == null) {
            quads[index] = stretch ? stretched(base, SPRITES[index]) : new RetexturedBakedQuad(base, SPRITES[index]);
        }
        return quads[index];
    }

    /** Whether the quad spans the whole block in both directions of its plane (a full face). */
    public static boolean isFullFace(BakedQuad quad) {

        float[][] bounds = bounds(quad);
        return bounds[1][0] - bounds[0][0] > 0.99F && bounds[1][1] - bounds[0][1] > 0.99F;
    }

    private static int[] planeAxes(Direction direction) {

        return switch (direction.getAxis()) {
            case X -> new int[]{2, 1};
            case Y -> new int[]{0, 2};
            case Z -> new int[]{0, 1};
        };
    }

    private static float[][] bounds(BakedQuad quad) {

        int stride = DefaultVertexFormat.BLOCK.getIntegerSize();
        int[] axes = planeAxes(quad.getDirection());
        int[] vertices = quad.getVertices();
        float[][] bounds = {{Float.MAX_VALUE, Float.MAX_VALUE}, {-Float.MAX_VALUE, -Float.MAX_VALUE}};
        for (int i = 0; i < 4; ++i) {
            for (int a = 0; a < 2; ++a) {
                float p = Float.intBitsToFloat(vertices[i * stride + axes[a]]);
                bounds[0][a] = Math.min(bounds[0][a], p);
                bounds[1][a] = Math.max(bounds[1][a], p);
            }
        }
        return bounds;
    }

    /** The whole overlay mapped onto the quad (the corner brackets are symmetric, so orientation does not matter). */
    private static BakedQuad stretched(BakedQuad base, TextureAtlasSprite sprite) {

        int stride = DefaultVertexFormat.BLOCK.getIntegerSize();
        int[] axes = planeAxes(base.getDirection());
        float[][] bounds = bounds(base);
        int[] vertices = Arrays.copyOf(base.getVertices(), base.getVertices().length);
        for (int i = 0; i < 4; ++i) {
            float a = Float.intBitsToFloat(vertices[i * stride + axes[0]]);
            float b = Float.intBitsToFloat(vertices[i * stride + axes[1]]);
            float u = (a - bounds[0][0]) / Math.max(1.0E-4F, bounds[1][0] - bounds[0][0]) * 16.0F;
            float v = 16.0F - (b - bounds[0][1]) / Math.max(1.0E-4F, bounds[1][1] - bounds[0][1]) * 16.0F;
            vertices[i * stride + 4] = Float.floatToRawIntBits(sprite.getU(u));
            vertices[i * stride + 5] = Float.floatToRawIntBits(sprite.getV(v));
        }
        return new BakedQuad(vertices, -1, base.getDirection(), sprite, base.isShade());
    }

}
