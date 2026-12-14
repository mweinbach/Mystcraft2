package cofh.thermaldynamics.util.vec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An axis-aligned box with mutable corners, as CodeChickenLib's {@code Cuboid6}.
 */
public class Cuboid6 {

    public static final Cuboid6 FULL = new Cuboid6(0, 0, 0, 1, 1, 1);

    public Vector3 min;
    public Vector3 max;

    public Cuboid6(Vector3 min, Vector3 max) {

        this.min = min;
        this.max = max;
    }

    public Cuboid6(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        this(new Vector3(minX, minY, minZ), new Vector3(maxX, maxY, maxZ));
    }

    public Cuboid6(AABB aabb) {

        this(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ);
    }

    public Cuboid6 copy() {

        return new Cuboid6(min.copy(), max.copy());
    }

    public Cuboid6 add(Vector3 v) {

        min.add(v);
        max.add(v);
        return this;
    }

    public Cuboid6 add(BlockPos pos) {

        min.add(pos);
        max.add(pos);
        return this;
    }

    public Cuboid6 subtract(Vector3 v) {

        min.subtract(v);
        max.subtract(v);
        return this;
    }

    public Cuboid6 expand(double d) {

        min.add(-d, -d, -d);
        max.add(d, d, d);
        return this;
    }

    /** Transforms both corners, then re-sorts them so min stays below max. */
    public Cuboid6 apply(Transformation t) {

        t.apply(min);
        t.apply(max);
        double temp;
        if (min.x > max.x) {
            temp = min.x;
            min.x = max.x;
            max.x = temp;
        }
        if (min.y > max.y) {
            temp = min.y;
            min.y = max.y;
            max.y = temp;
        }
        if (min.z > max.z) {
            temp = min.z;
            min.z = max.z;
            max.z = temp;
        }
        return this;
    }

    public boolean intersects(Cuboid6 b) {

        return max.x > b.min.x && b.max.x > min.x && max.y > b.min.y && b.max.y > min.y && max.z > b.min.z && b.max.z > min.z;
    }

    public AABB aabb() {

        return new AABB(min.x, min.y, min.z, max.x, max.y, max.z);
    }

    public VoxelShape shape() {

        return Shapes.box(Math.max(0, min.x), Math.max(0, min.y), Math.max(0, min.z), Math.min(1, max.x), Math.min(1, max.y), Math.min(1, max.z));
    }

    @Override
    public String toString() {

        return "Cuboid6(" + min + ", " + max + ")";
    }

}
