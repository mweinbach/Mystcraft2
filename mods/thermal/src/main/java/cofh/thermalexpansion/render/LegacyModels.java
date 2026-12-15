package cofh.thermalexpansion.render;

import com.mojang.datafixers.util.Pair;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.model.ModelVariantProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Code-built models of the Thermal Expansion 1.12 blocks (1.12 baked them at runtime with CCL "bakeries", so there are
 * no model files to port). A block registers a {@link Factory} and the sprites it uses; its block states and its
 * inventory item then load the factory's baked model, which borrows {@code minecraft:block/block}'s display transforms.
 */
@Environment (EnvType.CLIENT)
public final class LegacyModels {

    /** Builds a baked model once the atlas has the model's sprites. */
    public interface Factory {

        BakedModel bake(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms);

    }

    private record Entry(List<ResourceLocation> sprites, Factory factory) {

    }

    private static final ResourceLocation BLOCK_PARENT = new ResourceLocation("minecraft", "block/block");
    private static final Map<ResourceLocation, Entry> MODELS = new HashMap<>();
    private static boolean registered;

    private LegacyModels() {

    }

    /** {@code id} is the block (and item) registry name. */
    public static void register(ResourceLocation id, List<ResourceLocation> sprites, Factory factory) {

        MODELS.put(id, new Entry(sprites, factory));
        if (!registered) {
            registered = true;
            ModelLoadingRegistry.INSTANCE.registerVariantProvider(manager -> (ModelVariantProvider) (modelId, context) -> {
                Entry entry = MODELS.get(new ResourceLocation(modelId.getNamespace(), modelId.getPath()));
                return entry == null ? null : new Unbaked(entry);
            });
        }
    }

    private static final class Unbaked implements UnbakedModel {

        private final Entry entry;

        Unbaked(Entry entry) {

            this.entry = entry;
        }

        @Override
        public Collection<ResourceLocation> getDependencies() {

            return List.of(BLOCK_PARENT);
        }

        @Override
        public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

            modelGetter.apply(BLOCK_PARENT).getMaterials(modelGetter, missingTextureErrors);
            return entry.sprites.stream().map(s -> new Material(TextureAtlas.LOCATION_BLOCKS, s)).toList();
        }

        @Nullable
        @Override
        public BakedModel bake(ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state, ResourceLocation location) {

            ItemTransforms transforms = ItemTransforms.NO_TRANSFORMS;
            if (bakery.getModel(BLOCK_PARENT) instanceof BlockModel blockModel) {
                transforms = blockModel.getTransforms();
            }
            return entry.factory.bake(id -> spriteGetter.apply(new Material(TextureAtlas.LOCATION_BLOCKS, id)), transforms);
        }

    }

}
