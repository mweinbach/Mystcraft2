package cofh.lib.client.model;

import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.Material;

/**
 * What a custom model geometry may ask of the JSON model that declared it: textures, lighting flags and
 * transforms, resolved through the model's parents.
 */
public interface IGeometryBakingContext {

    String getModelName();

    boolean hasMaterial(String name);

    Material getMaterialFor(String name);

    boolean isGui3d();

    boolean useBlockLight();

    boolean useAmbientOcclusion();

    ItemTransforms getItemTransforms();

    default Transformation getRootTransform() {

        return Transformation.identity();
    }

    /**
     * Reads the "visibility" object of the model JSON (or of its parents).
     */
    boolean isComponentVisible(String component, boolean fallback);

}
