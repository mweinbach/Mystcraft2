package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.Duct;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Unbaked form of {@link DuctBakedModel}: asks the atlas for every duct sprite and borrows the item display
 * transforms of {@code minecraft:block/block} (1.12 used CCL's {@code TransformUtils.DEFAULT_BLOCK}).
 */
@Environment (EnvType.CLIENT)
public class DuctUnbakedModel implements UnbakedModel {

    private static final ResourceLocation BLOCK_PARENT = new ResourceLocation("minecraft", "block/block");

    private final Duct duct;

    public DuctUnbakedModel(Duct duct) {

        this.duct = duct;
    }

    @Override
    public Collection<ResourceLocation> getDependencies() {

        return List.of(BLOCK_PARENT);
    }

    @Override
    public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

        modelGetter.apply(BLOCK_PARENT).getMaterials(modelGetter, missingTextureErrors);
        return DuctSprites.materials();
    }

    @Nullable
    @Override
    public BakedModel bake(ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state, ResourceLocation location) {

        ItemTransforms transforms = ItemTransforms.NO_TRANSFORMS;
        UnbakedModel parent = bakery.getModel(BLOCK_PARENT);
        if (parent instanceof BlockModel blockModel) {
            transforms = blockModel.getTransforms();
        }
        return new DuctBakedModel(duct, transforms);
    }

}
