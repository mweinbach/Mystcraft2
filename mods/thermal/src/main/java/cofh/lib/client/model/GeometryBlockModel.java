package cofh.lib.client.model;

import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * A vanilla {@link BlockModel} that also carries the custom geometry named by its JSON "loader" key (or inherits it
 * from a parent). Parents, textures and display transforms resolve exactly as for vanilla models.
 */
public class GeometryBlockModel extends BlockModel implements IGeometryBakingContext {

    @Nullable
    private final IUnbakedGeometry<?> geometry;
    private final Map<String, Boolean> visibility;

    GeometryBlockModel(BlockModel base, @Nullable IUnbakedGeometry<?> geometry, Map<String, Boolean> visibility) {

        super(base.parentLocation, base.getElements(), base.textureMap, base.hasAmbientOcclusion(), base.getGuiLight(), base.getTransforms(), base.getOverrides());
        this.geometry = geometry;
        this.visibility = visibility;
    }

    @Nullable
    public IUnbakedGeometry<?> getGeometry() {

        BlockModel model = this;
        while (model != null) {
            if (model instanceof GeometryBlockModel geo && geo.geometry != null) {
                return geo.geometry;
            }
            model = model.parent;
        }
        return null;
    }

    @Override
    public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

        Set<Material> materials = new LinkedHashSet<>(super.getMaterials(modelGetter, missingTextureErrors));
        IUnbakedGeometry<?> geo = getGeometry();
        if (geo != null) {
            materials.addAll(geo.getMaterials(this, modelGetter, missingTextureErrors));
        }
        return materials;
    }

    @Override
    public BakedModel bake(ModelBakery bakery, BlockModel owner, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ResourceLocation location, boolean guiLight3d) {

        IUnbakedGeometry<?> geo = getGeometry();
        if (geo == null) {
            return super.bake(bakery, owner, spriteGetter, modelState, location, guiLight3d);
        }
        ItemOverrides overrides = getOverrides().isEmpty() ? ItemOverrides.EMPTY : new ItemOverrides(bakery, owner, bakery::getModel, getOverrides());
        return geo.bake(this, bakery, spriteGetter, modelState, overrides, location);
    }

    // region IGeometryBakingContext
    @Override
    public String getModelName() {

        return name;
    }

    @Override
    public boolean hasMaterial(String name) {

        return hasTexture(name);
    }

    @Override
    public Material getMaterialFor(String name) {

        return getMaterial(name);
    }

    @Override
    public boolean isGui3d() {

        return true;
    }

    @Override
    public boolean useBlockLight() {

        return getGuiLight().lightLikeBlock();
    }

    @Override
    public boolean useAmbientOcclusion() {

        return hasAmbientOcclusion();
    }

    // Named apart from BlockModel's getTransforms/getMaterial: production renames vanilla's methods, so an
    // interface method sharing their names would be left unimplemented.
    @Override
    public ItemTransforms getItemTransforms() {

        return getTransforms();
    }

    @Override
    public boolean isComponentVisible(String component, boolean fallback) {

        BlockModel model = this;
        while (model != null) {
            if (model instanceof GeometryBlockModel geo && geo.visibility.containsKey(component)) {
                return geo.visibility.get(component);
            }
            model = model.parent;
        }
        return fallback;
    }
    // endregion

    static Map<String, Boolean> readVisibility(JsonObject json) {

        Map<String, Boolean> map = new java.util.HashMap<>();
        if (json.has("visibility") && json.get("visibility").isJsonObject()) {
            for (var entry : json.getAsJsonObject("visibility").entrySet()) {
                map.put(entry.getKey(), entry.getValue().getAsBoolean());
            }
        }
        return map;
    }

}
