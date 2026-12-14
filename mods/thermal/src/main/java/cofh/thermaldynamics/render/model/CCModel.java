package cofh.thermaldynamics.render.model;

import cofh.thermaldynamics.util.vec.Cuboid6;
import cofh.thermaldynamics.util.vec.Rotation;
import cofh.thermaldynamics.util.vec.Transformation;
import cofh.thermaldynamics.util.vec.Vector3;

/**
 * A list of quads (four {@link Vertex5}s each) with the geometry operations Thermal Dynamics 1.12 used from
 * CodeChickenLib's {@code CCModel}. Rendering is done by the client's {@code DuctQuadEmitter}, which maps the
 * [0, 1] texture coordinates onto a sprite.
 */
public class CCModel {

    public static final double RENDER_OFFSET = 1.0D / 1024.0D;

    public Vertex5[] verts;

    public CCModel(int numVerts) {

        verts = new Vertex5[numVerts];
    }

    /** Vertex mode 7 (quads) is the only mode Thermal Dynamics used. */
    public static CCModel newModel(int vertexMode, int numVerts) {

        return new CCModel(numVerts);
    }

    public static CCModel quadModel(int numVerts) {

        return new CCModel(numVerts);
    }

    public CCModel copy() {

        CCModel model = new CCModel(verts.length);
        for (int i = 0; i < verts.length; i++) {
            model.verts[i] = verts[i] == null ? null : verts[i].copy();
        }
        return model;
    }

    // region GENERATION

    public CCModel generateBlock(int i, Cuboid6 bounds) {

        return generateBlock(i, bounds, 0);
    }

    public CCModel generateBlock(int i, Cuboid6 bounds, int mask) {

        return generateBlock(i, bounds.min.x, bounds.min.y, bounds.min.z, bounds.max.x, bounds.max.y, bounds.max.z, mask);
    }

    public CCModel generateBlock(int i, double x1, double y1, double z1, double x2, double y2, double z2) {

        return generateBlock(i, x1, y1, z1, x2, y2, z2, 0);
    }

    /**
     * Six faces of a box with block-space texture coordinates; a set bit in {@code mask} skips that side.
     */
    public CCModel generateBlock(int i, double x1, double y1, double z1, double x2, double y2, double z2, int mask) {

        Cuboid6 c = new Cuboid6(x1, y1, z1, x2, y2, z2);
        for (int s = 0; s < 6; s++) {
            if ((mask & (1 << s)) != 0) {
                continue;
            }
            Vertex5[] face = cuboidFace(c, s);
            for (Vertex5 v : face) {
                verts[i++] = v;
            }
        }
        return this;
    }

    /**
     * The four vertices of one side of a cuboid, in front-facing order, with texture coordinates taken from the
     * block-space position (CCL's {@code BlockFace#loadCuboidFace}).
     */
    public static Vertex5[] cuboidFace(Cuboid6 c, int side) {

        double x1 = c.min.x, y1 = c.min.y, z1 = c.min.z;
        double x2 = c.max.x, y2 = c.max.y, z2 = c.max.z;
        return switch (side) {
            case 0 -> new Vertex5[]{new Vertex5(x1, y1, z2, x1, z2), new Vertex5(x1, y1, z1, x1, z1), new Vertex5(x2, y1, z1, x2, z1), new Vertex5(x2, y1, z2, x2, z2)};
            case 1 -> new Vertex5[]{new Vertex5(x2, y2, z2, x2, z2), new Vertex5(x2, y2, z1, x2, z1), new Vertex5(x1, y2, z1, x1, z1), new Vertex5(x1, y2, z2, x1, z2)};
            case 2 -> new Vertex5[]{new Vertex5(x1, y1, z1, 1 - x1, 1 - y1), new Vertex5(x1, y2, z1, 1 - x1, 1 - y2), new Vertex5(x2, y2, z1, 1 - x2, 1 - y2), new Vertex5(x2, y1, z1, 1 - x2, 1 - y1)};
            case 3 -> new Vertex5[]{new Vertex5(x2, y1, z2, x2, 1 - y1), new Vertex5(x2, y2, z2, x2, 1 - y2), new Vertex5(x1, y2, z2, x1, 1 - y2), new Vertex5(x1, y1, z2, x1, 1 - y1)};
            case 4 -> new Vertex5[]{new Vertex5(x1, y1, z2, z2, 1 - y1), new Vertex5(x1, y2, z2, z2, 1 - y2), new Vertex5(x1, y2, z1, z1, 1 - y2), new Vertex5(x1, y1, z1, z1, 1 - y1)};
            default -> new Vertex5[]{new Vertex5(x2, y1, z1, 1 - z1, 1 - y1), new Vertex5(x2, y2, z1, 1 - z1, 1 - y2), new Vertex5(x2, y2, z2, 1 - z2, 1 - y2), new Vertex5(x2, y1, z2, 1 - z2, 1 - y1)};
        };
    }

    /**
     * A box with a Minecraft-model-style texture unwrap (CCL's {@code generateBox}): position and size in pixels divided
     * by {@code f}, texture origin and size in pixels.
     */
    public CCModel generateBox(int i, double x1, double y1, double z1, double w, double h, double d, double tx, double ty, double tw, double th, double f) {

        double u1, v1, u2, v2;
        double x2 = x1 + w;
        double y2 = y1 + h;
        double z2 = z1 + d;
        x1 /= f;
        x2 /= f;
        y1 /= f;
        y2 /= f;
        z1 /= f;
        z2 /= f;

        // bottom
        u1 = (tx + d + w) / tw;
        v1 = (ty + d) / th;
        u2 = (tx + d * 2 + w) / tw;
        v2 = ty / th;
        verts[i++] = new Vertex5(x1, y1, z2, u1, v2);
        verts[i++] = new Vertex5(x1, y1, z1, u1, v1);
        verts[i++] = new Vertex5(x2, y1, z1, u2, v1);
        verts[i++] = new Vertex5(x2, y1, z2, u2, v2);

        // top
        u1 = (tx + d) / tw;
        v1 = (ty + d) / th;
        u2 = (tx + d + w) / tw;
        v2 = ty / th;
        verts[i++] = new Vertex5(x2, y2, z2, u2, v2);
        verts[i++] = new Vertex5(x2, y2, z1, u2, v1);
        verts[i++] = new Vertex5(x1, y2, z1, u1, v1);
        verts[i++] = new Vertex5(x1, y2, z2, u1, v2);

        // front
        u1 = (tx + d + w) / tw;
        v1 = (ty + d) / th;
        u2 = (tx + d) / tw;
        v2 = (ty + d + h) / th;
        verts[i++] = new Vertex5(x1, y1, z1, u1, v2);
        verts[i++] = new Vertex5(x1, y2, z1, u1, v1);
        verts[i++] = new Vertex5(x2, y2, z1, u2, v1);
        verts[i++] = new Vertex5(x2, y1, z1, u2, v2);

        // back
        u1 = (tx + d * 2 + w * 2) / tw;
        v1 = (ty + d) / th;
        u2 = (tx + d * 2 + w) / tw;
        v2 = (ty + d + h) / th;
        verts[i++] = new Vertex5(x2, y1, z2, u1, v2);
        verts[i++] = new Vertex5(x2, y2, z2, u1, v1);
        verts[i++] = new Vertex5(x1, y2, z2, u2, v1);
        verts[i++] = new Vertex5(x1, y1, z2, u2, v2);

        // left
        u1 = (tx + d) / tw;
        v1 = (ty + d) / th;
        u2 = tx / tw;
        v2 = (ty + d + h) / th;
        verts[i++] = new Vertex5(x1, y1, z2, u1, v2);
        verts[i++] = new Vertex5(x1, y2, z2, u1, v1);
        verts[i++] = new Vertex5(x1, y2, z1, u2, v1);
        verts[i++] = new Vertex5(x1, y1, z1, u2, v2);

        // right
        u1 = (tx + d * 2 + w) / tw;
        v1 = (ty + d) / th;
        u2 = (tx + d + w) / tw;
        v2 = (ty + d + h) / th;
        verts[i++] = new Vertex5(x2, y1, z1, u1, v2);
        verts[i++] = new Vertex5(x2, y2, z1, u1, v1);
        verts[i++] = new Vertex5(x2, y2, z2, u2, v1);
        verts[i++] = new Vertex5(x2, y1, z2, u2, v2);
        return this;
    }

    /** Copies quads with reversed winding, so they face the other way. */
    public static void generateBackface(CCModel src, int srcpos, CCModel dst, int destpos, int length) {

        for (int i = 0; i < length; i += 4) {
            int s = i + srcpos;
            int d = i + destpos;
            dst.verts[d] = src.verts[s].copy();
            for (int k = 1; k < 4; k++) {
                dst.verts[d + k] = src.verts[s + 4 - k].copy();
            }
        }
    }

    /** Fills every other entry of {@code models} with a rotated copy of {@code models[side]}. */
    public static void generateSidedModels(CCModel[] models, int side, Vector3 point) {

        for (int s = 0; s < 6; s++) {
            if (s != side) {
                models[s] = models[side].sidedCopy(side, s, point);
            }
        }
    }

    public CCModel sidedCopy(int side1, int side2, Vector3 point) {

        return copy().apply(new Transformation.TransformationList(Rotation.SIDE_ROTATIONS[side1].inverse(), Rotation.SIDE_ROTATIONS[side2]).at(point));
    }

    public CCModel backfacedCopy() {

        CCModel model = new CCModel(verts.length);
        generateBackface(this, 0, model, 0, verts.length);
        return model;
    }
    // endregion

    public CCModel apply(Transformation t) {

        for (Vertex5 v : verts) {
            if (v != null) {
                v.apply(t);
            }
        }
        return this;
    }

    /** Pulls each quad's texture coordinates towards its centre, hiding sampling seams. */
    public CCModel shrinkUVs(double d) {

        for (int k = 0; k + 3 < verts.length; k += 4) {
            double cu = 0, cv = 0;
            for (int i = 0; i < 4; i++) {
                cu += verts[k + i].uv.u;
                cv += verts[k + i].uv.v;
            }
            cu /= 4;
            cv /= 4;
            for (int i = 0; i < 4; i++) {
                Vertex5 vert = verts[k + i];
                vert.uv.u += vert.uv.u < cu ? d : -d;
                vert.uv.v += vert.uv.v < cv ? d : -d;
            }
        }
        return this;
    }

    /** Normals are computed per quad when emitting; kept for parity with upstream call chains. */
    public CCModel computeNormals() {

        return this;
    }

    /** Diffuse shading is applied by the Fabric renderer; kept for parity with upstream call chains. */
    public CCModel computeLighting() {

        return this;
    }

}
