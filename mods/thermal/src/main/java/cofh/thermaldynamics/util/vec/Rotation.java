package cofh.thermaldynamics.util.vec;

/**
 * A right-handed rotation about an axis through the origin, as CodeChickenLib's {@code Rotation}.
 */
public class Rotation extends Transformation {

    /**
     * Rotations taking the down side (0) to each side, matching CCL's {@code Rotation.sideRotations}.
     */
    public static final Transformation[] SIDE_ROTATIONS = new Transformation[]{
            IDENTITY,
            new Rotation(Math.PI, 1, 0, 0),
            new Rotation(Math.PI / 2, 1, 0, 0),
            new Rotation(-Math.PI / 2, 1, 0, 0),
            new Rotation(-Math.PI / 2, 0, 0, 1),
            new Rotation(Math.PI / 2, 0, 0, 1)
    };

    public final double angle;
    public final Vector3 axis;
    private final double[] m = new double[9];

    public Rotation(double angle, double x, double y, double z) {

        this(angle, new Vector3(x, y, z));
    }

    public Rotation(double angle, Vector3 axis) {

        this.angle = angle;
        this.axis = axis.copy().normalize();
        double c = clean(Math.cos(angle));
        double s = clean(Math.sin(angle));
        double t = 1 - c;
        double x = this.axis.x, y = this.axis.y, z = this.axis.z;
        m[0] = clean(t * x * x + c);
        m[1] = clean(t * x * y - s * z);
        m[2] = clean(t * x * z + s * y);
        m[3] = clean(t * x * y + s * z);
        m[4] = clean(t * y * y + c);
        m[5] = clean(t * y * z - s * x);
        m[6] = clean(t * x * z - s * y);
        m[7] = clean(t * y * z + s * x);
        m[8] = clean(t * z * z + c);
    }

    private static double clean(double d) {

        if (Math.abs(d) < 1E-12) {
            return 0;
        }
        if (Math.abs(d - 1) < 1E-12) {
            return 1;
        }
        if (Math.abs(d + 1) < 1E-12) {
            return -1;
        }
        return d;
    }

    @Override
    public void apply(Vector3 v) {

        double nx = m[0] * v.x + m[1] * v.y + m[2] * v.z;
        double ny = m[3] * v.x + m[4] * v.y + m[5] * v.z;
        double nz = m[6] * v.x + m[7] * v.y + m[8] * v.z;
        v.set(nx, ny, nz);
    }

    @Override
    public void applyN(Vector3 normal) {

        apply(normal);
    }

    @Override
    public Transformation inverse() {

        return new Rotation(-angle, axis);
    }

}
