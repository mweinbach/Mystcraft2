package cofh.thermaldynamics.util.vec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An affine transformation of {@link Vector3}s: the subset of CodeChickenLib's transformations Thermal Dynamics 1.12
 * used. Applied in place.
 */
public abstract class Transformation {

    public abstract void apply(Vector3 vec);

    /** Transforms a normal vector (no translation). */
    public abstract void applyN(Vector3 normal);

    public abstract Transformation inverse();

    /** This transformation about a point. */
    public Transformation at(Vector3 point) {

        return new TransformationList(new Translation(-point.x, -point.y, -point.z), this, new Translation(point));
    }

    public TransformationList with(Transformation t) {

        return new TransformationList(this, t);
    }

    public static final Transformation IDENTITY = new Transformation() {

        @Override
        public void apply(Vector3 vec) {

        }

        @Override
        public void applyN(Vector3 normal) {

        }

        @Override
        public Transformation inverse() {

            return this;
        }

        @Override
        public Transformation at(Vector3 point) {

            return this;
        }
    };

    public static class TransformationList extends Transformation {

        final List<Transformation> transforms = new ArrayList<>();

        public TransformationList(Transformation... t) {

            transforms.addAll(Arrays.asList(t));
        }

        @Override
        public void apply(Vector3 vec) {

            for (Transformation t : transforms) {
                t.apply(vec);
            }
        }

        @Override
        public void applyN(Vector3 normal) {

            for (Transformation t : transforms) {
                t.applyN(normal);
            }
        }

        @Override
        public Transformation inverse() {

            TransformationList list = new TransformationList();
            for (int i = transforms.size() - 1; i >= 0; i--) {
                list.transforms.add(transforms.get(i).inverse());
            }
            return list;
        }

        @Override
        public TransformationList with(Transformation t) {

            transforms.add(t);
            return this;
        }

    }

}
