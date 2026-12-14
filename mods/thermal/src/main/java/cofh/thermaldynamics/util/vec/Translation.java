package cofh.thermaldynamics.util.vec;

public class Translation extends Transformation {

    public final Vector3 vec;

    public Translation(Vector3 vec) {

        this.vec = vec.copy();
    }

    public Translation(double x, double y, double z) {

        this(new Vector3(x, y, z));
    }

    @Override
    public void apply(Vector3 v) {

        v.add(vec);
    }

    @Override
    public void applyN(Vector3 normal) {

    }

    @Override
    public Transformation inverse() {

        return new Translation(-vec.x, -vec.y, -vec.z);
    }

}
