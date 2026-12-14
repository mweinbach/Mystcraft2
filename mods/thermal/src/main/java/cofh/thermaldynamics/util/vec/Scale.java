package cofh.thermaldynamics.util.vec;

public class Scale extends Transformation {

    public final Vector3 factor;

    public Scale(double x, double y, double z) {

        this.factor = new Vector3(x, y, z);
    }

    public Scale(double d) {

        this(d, d, d);
    }

    @Override
    public void apply(Vector3 vec) {

        vec.multiply(factor.x, factor.y, factor.z);
    }

    @Override
    public void applyN(Vector3 normal) {

        normal.multiply(1 / factor.x, 1 / factor.y, 1 / factor.z).normalize();
    }

    @Override
    public Transformation inverse() {

        return new Scale(1 / factor.x, 1 / factor.y, 1 / factor.z);
    }

}
