package cofh.thermalexpansion.block.light;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The nine Illuminator / Lamp styles of Thermal Expansion 1.7.10 ({@code BlockLight.models} and
 * {@code getTransformation}): full block, flat, button, tall, wide, torch, display, pole and slab, each a box in a
 * floor-mounted frame turned to the face the light is attached to (its alignment; wide and display also use bit 3 of
 * the alignment for a quarter turn, and the torch leans out of walls like 1.7.10's {@code TorchTransformation}).
 */
public final class LightShapes {

    public static final int STYLES = 9;
    public static final String[] STYLE_NAMES = {"block", "flat", "button", "tall", "wide", "torch", "display", "pole", "slab"};

    /** 1.7.10 {@code BlockLight.models}, in block units (x0, y0, z0, x1, y1, z1). */
    public static final double[][] MODELS = {
            {0, 0, 0, 1, 1, 1},
            {1 / 16D, 0, 1 / 16D, 15 / 16D, 2 / 16D, 15 / 16D},
            {0.5 - 2 / 16D, 0, 0.5 - 2 / 16D, 0.5 + 2 / 16D, 2 / 16D, 0.5 + 2 / 16D},
            {0.5 - 3 / 16D, 0, 0.5 - 3 / 16D, 0.5 + 3 / 16D, 7 / 16D, 0.5 + 3 / 16D},
            {0.5 - 2 / 16D, 0, 0, 0.5 + 2 / 16D, 2 / 16D, 1},
            {0.5 - 1 / 16D, 0, 0.5 - 1 / 16D, 0.5 + 1 / 16D, 10 / 16D, 0.5 + 1 / 16D},
            {0.5 - 2 / 16D, 0, 4 / 16D, 0.5 + 2 / 16D, 2 / 16D, 12 / 16D},
            {0.5 - 2 / 16D, 0, 0.5 - 2 / 16D, 0.5 + 2 / 16D, 1, 0.5 + 2 / 16D},
            {0, 0, 0, 1, 0.5, 1}
    };

    private static final VoxelShape[] SHAPES = new VoxelShape[STYLES * 16];

    private LightShapes() {

    }

    /** 1.7.10 {@code setTileAlignment}: the alignment a style gets when attached to {@code side} (wide/display: {@code quarter}). */
    public static int alignmentFor(int style, int side, boolean quarter) {

        return switch (style) {
            case 0 -> 0;
            case 4, 6 -> side | (quarter ? 8 : 0);
            default -> side;
        };
    }

    /** Transforms a point of the floor-mounted model to the block (CCL sideRotations / quarterRotations about the centre). */
    public static double[] transform(int style, int alignment, double x, double y, double z) {

        double[] p = {x, y, z};
        switch (style) {
            case 1, 2, 3, 7, 8 -> side(p, alignment & 7);
            case 4, 6 -> {
                if ((alignment >> 3) != 0) {
                    double t = p[0];
                    p[0] = 1 - p[2];
                    p[2] = t;
                }
                side(p, alignment & 7);
            }
            case 5 -> torch(p, alignment & 7);
            default -> {
            }
        }
        return p;
    }

    private static void side(double[] p, int side) {

        double x = p[0] - 0.5, y = p[1] - 0.5, z = p[2] - 0.5;
        switch (side) {
            case 1 -> { // pi about X
                y = -y;
                z = -z;
            }
            case 2 -> { // pi/2 about X
                double t = y;
                y = -z;
                z = t;
            }
            case 3 -> { // -pi/2 about X
                double t = y;
                y = z;
                z = -t;
            }
            case 4 -> { // -pi/2 about Z
                double t = x;
                x = y;
                y = -t;
            }
            case 5 -> { // pi/2 about Z
                double t = x;
                x = -y;
                y = t;
            }
            default -> {
            }
        }
        p[0] = x + 0.5;
        p[1] = y + 0.5;
        p[2] = z + 0.5;
    }

    /** 1.7.10 {@code TorchTransformation}: wall torches shift toward the wall (more at the bottom) and up 3/16. */
    private static void torch(double[] p, int alignment) {

        if (alignment > 1 && alignment < 6) {
            double amt = 0.25;
            if (p[1] <= 0.5) {
                amt += 0.25;
            }
            switch (alignment) {
                case 2 -> p[2] -= amt;
                case 3 -> p[2] += amt;
                case 4 -> p[0] -= amt;
                case 5 -> p[0] += amt;
                default -> {
                }
            }
            p[1] += 3. / 16;
        } else if (alignment == 1) {
            p[1] = 1 - p[1];
            p[2] = 1 - p[2];
        }
    }

    /** The light's box in the block (bounds of the transformed model, clamped to the block). */
    public static AABB bounds(int style, int alignment) {

        double[] m = MODELS[Math.floorMod(style, STYLES)];
        double minX = 1, minY = 1, minZ = 1, maxX = 0, maxY = 0, maxZ = 0;
        for (int i = 0; i < 8; i++) {
            double[] p = transform(style, alignment, (i & 1) == 0 ? m[0] : m[3], (i & 2) == 0 ? m[1] : m[4], (i & 4) == 0 ? m[2] : m[5]);
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            minZ = Math.min(minZ, p[2]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
            maxZ = Math.max(maxZ, p[2]);
        }
        return new AABB(clamp(minX), clamp(minY), clamp(minZ), clamp(maxX), clamp(maxY), clamp(maxZ));
    }

    private static double clamp(double v) {

        return Math.max(0, Math.min(1, v));
    }

    public static VoxelShape shape(int style, int alignment) {

        int key = Math.floorMod(style, STYLES) * 16 + (alignment & 15);
        VoxelShape shape = SHAPES[key];
        if (shape == null) {
            AABB box = bounds(style, alignment);
            shape = SHAPES[key] = Shapes.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        }
        return shape;
    }

    /** 1.7.10 {@code getBoundingBox}: buttons and torches have no collision. */
    public static boolean collides(int style) {

        return style != 2 && style != 5;
    }

}
