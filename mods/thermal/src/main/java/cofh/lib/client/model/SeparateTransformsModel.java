package cofh.lib.client.model;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Function;

/**
 * Native Fabric replacement for Forge's {@code forge:separate_transforms} model loader: a base model plus one model per
 * display perspective ("gui", "ground", "fixed", ...). The baked model renders as its base; {@code
 * cofh.core.mixin.client.ItemRendererMixin} swaps in the perspective's model where vanilla picks the trident's and
 * spyglass's inventory models.
 */
@Environment (EnvType.CLIENT)
public class SeparateTransformsModel implements IUnbakedGeometry<SeparateTransformsModel> {

    private static final Map<String, ItemTransforms.TransformType> PERSPECTIVES = ImmutableMap.<String, ItemTransforms.TransformType>builder()
            .put("thirdperson_lefthand", ItemTransforms.TransformType.THIRD_PERSON_LEFT_HAND)
            .put("thirdperson_righthand", ItemTransforms.TransformType.THIRD_PERSON_RIGHT_HAND)
            .put("firstperson_lefthand", ItemTransforms.TransformType.FIRST_PERSON_LEFT_HAND)
            .put("firstperson_righthand", ItemTransforms.TransformType.FIRST_PERSON_RIGHT_HAND)
            .put("head", ItemTransforms.TransformType.HEAD)
            .put("gui", ItemTransforms.TransformType.GUI)
            .put("ground", ItemTransforms.TransformType.GROUND)
            .put("fixed", ItemTransforms.TransformType.FIXED)
            .build();

    private static final ItemModelGenerator ITEM_MODEL_GENERATOR = new ItemModelGenerator();

    private final BlockModel baseModel;
    private final Map<ItemTransforms.TransformType, BlockModel> perspectives;

    public SeparateTransformsModel(BlockModel baseModel, Map<ItemTransforms.TransformType, BlockModel> perspectives) {

        this.baseModel = baseModel;
        this.perspectives = perspectives;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides, ResourceLocation modelLocation) {

        EnumMap<ItemTransforms.TransformType, BakedModel> baked = new EnumMap<>(ItemTransforms.TransformType.class);
        for (Map.Entry<ItemTransforms.TransformType, BlockModel> entry : perspectives.entrySet()) {
            baked.put(entry.getKey(), bakePart(entry.getValue(), bakery, spriteGetter, modelState, modelLocation, context.useBlockLight()));
        }
        BakedModel base = bakePart(baseModel, bakery, spriteGetter, modelState, modelLocation, context.useBlockLight());
        return new Baked(base, baked, overrides, context.useBlockLight());
    }

    /**
     * Bakes one part the way {@code ModelBakery} bakes a top-level model: an {@code item/generated} part is first
     * expanded into its layer elements (Forge's {@code UnbakedGeometryHelper.bake} does the same). {@code BlockModel.bake}
     * alone gives an {@code item/generated} part no quads, so the Flux Trident's inventory icon was invisible.
     */
    private static BakedModel bakePart(BlockModel model, ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ResourceLocation modelLocation, boolean blockLight) {

        if (model.getRootModel() == ModelBakery.GENERATION_MARKER) {
            return ITEM_MODEL_GENERATOR.generateBlockModel(spriteGetter, model).bake(bakery, model, spriteGetter, modelState, modelLocation, false);
        }
        return model.bake(bakery, model, spriteGetter, modelState, modelLocation, blockLight);
    }

    @Override
    public Collection<Material> getMaterials(IGeometryBakingContext context, Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

        Set<Material> materials = new HashSet<>(baseModel.getMaterials(modelGetter, missingTextureErrors));
        for (BlockModel model : perspectives.values()) {
            materials.addAll(model.getMaterials(modelGetter, missingTextureErrors));
        }
        return materials;
    }

    /**
     * Renders as its base model; {@link #forPerspective} gives the model drawn in a display perspective.
     */
    public static class Baked implements BakedModel {

        private final BakedModel base;
        private final Map<ItemTransforms.TransformType, BakedModel> perspectives;
        private final ItemOverrides overrides;
        private final boolean blockLight;

        public Baked(BakedModel base, Map<ItemTransforms.TransformType, BakedModel> perspectives, ItemOverrides overrides, boolean blockLight) {

            this.base = base;
            this.perspectives = perspectives;
            this.overrides = overrides;
            this.blockLight = blockLight;
        }

        public BakedModel forPerspective(ItemTransforms.TransformType type) {

            return perspectives.getOrDefault(type, base);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {

            return base.getQuads(state, side, rand);
        }

        @Override
        public boolean useAmbientOcclusion() {

            return base.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {

            return base.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {

            return blockLight;
        }

        @Override
        public boolean isCustomRenderer() {

            return base.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {

            return base.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {

            return base.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {

            return overrides;
        }

    }

    public static class Loader implements IGeometryLoader<SeparateTransformsModel> {

        @Override
        public SeparateTransformsModel read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {

            BlockModel base = context.deserialize(GsonHelper.getAsJsonObject(json, "base"), BlockModel.class);
            EnumMap<ItemTransforms.TransformType, BlockModel> perspectives = new EnumMap<>(ItemTransforms.TransformType.class);
            JsonObject data = GsonHelper.getAsJsonObject(json, "perspectives", new JsonObject());
            for (Map.Entry<String, ItemTransforms.TransformType> entry : PERSPECTIVES.entrySet()) {
                if (data.has(entry.getKey())) {
                    perspectives.put(entry.getValue(), context.deserialize(GsonHelper.getAsJsonObject(data, entry.getKey()), BlockModel.class));
                }
            }
            return new SeparateTransformsModel(base, perspectives);
        }

    }

}
