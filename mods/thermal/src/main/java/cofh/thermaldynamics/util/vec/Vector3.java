package cofh.thermaldynamics.util.vec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Mutable 3D vector. A port-owned stand-in for the small part of CodeChickenLib's {@code Vector3} that Thermal
 * Dynamics 1.12 used (CCL is not available on 1.19.2 Fabric). Side indices follow {@code Direction} ordinals.
 */
public class Vector3 {

    public static final Vector3 ZERO = new Vector3(0, 0, 0);
    public static final Vector3 CENTER = new Vector3(0.5, 0.5, 0.5);

    public double x;
    public double y;
    public double z;

    public Vector3() {

    }

    public Vector3(double x, double y, double z) {

        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vector3(Vector3 v) {

        this(v.x, v.y, v.z);
    }

    public static Vector3 fromBlockPos(BlockPos pos) {

        return new Vector3(pos.getX(), pos.getY(), pos.getZ());
    }

    public static Vector3 fromTileCenter(BlockEntity tile) {

        return fromBlockPos(tile.getBlockPos()).add(0.5);
    }

    public Vector3 copy() {

        return new Vector3(this);
    }

    public Vector3 set(double x, double y, double z) {

        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public Vector3 set(Vector3 v) {

        return set(v.x, v.y, v.z);
    }

    public Vector3 add(double d) {

        return add(d, d, d);
    }

    public Vector3 add(double dx, double dy, double dz) {

        x += dx;
        y += dy;
        z += dz;
        return this;
    }

    public Vector3 add(Vector3 v) {

        return add(v.x, v.y, v.z);
    }

    public Vector3 add(BlockPos pos) {

        return add(pos.getX(), pos.getY(), pos.getZ());
    }

    public Vector3 subtract(double dx, double dy, double dz) {

        return add(-dx, -dy, -dz);
    }

    public Vector3 subtract(Vector3 v) {

        return add(-v.x, -v.y, -v.z);
    }

    public Vector3 multiply(double d) {

        return multiply(d, d, d);
    }

    public Vector3 multiply(double fx, double fy, double fz) {

        x *= fx;
        y *= fy;
        z *= fz;
        return this;
    }

    public Vector3 negate() {

        return multiply(-1);
    }

    public double dotProduct(Vector3 v) {

        return x * v.x + y * v.y + z * v.z;
    }

    public Vector3 crossProduct(Vector3 v) {

        double nx = y * v.z - z * v.y;
        double ny = z * v.x - x * v.z;
        double nz = x * v.y - y * v.x;
        return set(nx, ny, nz);
    }

    public double magSquared() {

        return x * x + y * y + z * z;
    }

    public double mag() {

        return Math.sqrt(magSquared());
    }

    public Vector3 normalize() {

        double d = mag();
        if (d != 0) {
            multiply(1 / d);
        }
        return this;
    }

    /** The coordinate along the axis of a side: y for down/up, z for north/south, x for west/east. */
    public double getSide(int side) {

        return switch (side) {
            case 0, 1 -> y;
            case 2, 3 -> z;
            default -> x;
        };
    }

    public Vector3 setSide(int side, double value) {

        switch (side) {
            case 0, 1 -> y = value;
            case 2, 3 -> z = value;
            default -> x = value;
        }
        return this;
    }

    public Vector3 apply(Transformation t) {

        t.apply(this);
        return this;
    }

    /** Equality with a small tolerance, as CCL's {@code equalsT}. */
    public boolean equalsT(Vector3 v) {

        return Math.abs(x - v.x) < 1E-5 && Math.abs(y - v.y) < 1E-5 && Math.abs(z - v.z) < 1E-5;
    }

    public Translation translation() {

        return new Translation(this);
    }

    public Vec3 vec3() {

        return new Vec3(x, y, z);
    }

    @Override
    public String toString() {

        return "Vector3(" + x + ", " + y + ", " + z + ")";
    }

}
