package cofh.thermaldynamics.render.model;

import cofh.thermaldynamics.util.vec.Transformation;
import cofh.thermaldynamics.util.vec.Vector3;

/**
 * A position with texture coordinates in [0, 1] sprite space, as CodeChickenLib's {@code Vertex5}.
 */
public class Vertex5 {

    public Vector3 vec;
    public UV uv;

    public Vertex5() {

        this(new Vector3(), new UV());
    }

    public Vertex5(Vector3 vec, UV uv) {

        this.vec = vec;
        this.uv = uv;
    }

    public Vertex5(double x, double y, double z, double u, double v) {

        this(new Vector3(x, y, z), new UV(u, v));
    }

    public Vertex5(Vector3 vec, double u, double v) {

        this(vec, new UV(u, v));
    }

    public Vertex5 set(double x, double y, double z, double u, double v) {

        vec.set(x, y, z);
        uv.set(u, v);
        return this;
    }

    public Vertex5 copy() {

        return new Vertex5(vec.copy(), uv.copy());
    }

    public Vertex5 apply(Transformation t) {

        t.apply(vec);
        return this;
    }

    public static class UV {

        public double u;
        public double v;

        public UV() {

        }

        public UV(double u, double v) {

            this.u = u;
            this.v = v;
        }

        public UV set(double u, double v) {

            this.u = u;
            this.v = v;
            return this;
        }

        public UV copy() {

            return new UV(u, v);
        }

        @Override
        public boolean equals(Object o) {

            return o instanceof UV other && Math.abs(u - other.u) < 1E-5 && Math.abs(v - other.v) < 1E-5;
        }

        @Override
        public int hashCode() {

            return 0;
        }

    }

}
