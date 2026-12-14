package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Item model of covers (1.12's {@code RenderItemCover}): the covering block's model clipped to a cover slab, with
 * block transforms; invalid covers show a barrier.
 */
@Environment (EnvType.CLIENT)
public class CoverItemModel implements UnbakedModel, BakedModel, FabricBakedModel {

    private static final ResourceLocation BLOCK_PARENT = new ResourceLocation("minecraft", "block/block");

    private ItemTransforms transforms = ItemTransforms.NO_TRANSFORMS;

    // region UnbakedModel
    @Override
    public Collection<ResourceLocation> getDependencies() {

        return List.of(BLOCK_PARENT);
    }

    @Override
    public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

        return modelGetter.apply(BLOCK_PARENT).getMaterials(modelGetter, missingTextureErrors);
    }

    @Nullable
    @Override
    public BakedModel bake(ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state, ResourceLocation location) {

        if (bakery.getModel(BLOCK_PARENT) instanceof BlockModel blockModel) {
            transforms = blockModel.getTransforms();
        }
        return this;
    }
    // endregion

    @Override
    public boolean isVanillaAdapter() {

        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

        BlockState state = CoverHelper.getCoverState(stack);
        CoverRenderer.renderItem(context.getEmitter(), state == null ? Blocks.BARRIER.defaultBlockState() : state);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {

        return Collections.emptyList();
    }

    @Override
    public boolean useAmbientOcclusion() {

        return false;
    }

    @Override
    public boolean isGui3d() {

        return true;
    }

    @Override
    public boolean usesBlockLight() {

        return true;
    }

    @Override
    public boolean isCustomRenderer() {

        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {

        return Minecraft.getInstance().getBlockRenderer().getBlockModel(Blocks.STONE.defaultBlockState()).getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {

        return transforms;
    }

    @Override
    public ItemOverrides getOverrides() {

        return ItemOverrides.EMPTY;
    }

}
