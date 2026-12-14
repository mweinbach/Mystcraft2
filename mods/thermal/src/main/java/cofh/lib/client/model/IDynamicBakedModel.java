package cofh.lib.client.model;

import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * A baked model whose quads depend on {@link ModelData} from the block entity's render attachment.
 */
public interface IDynamicBakedModel extends BakedModel, FabricBakedModel {

    List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData, @Nullable RenderType renderType);

    /**
     * Quads of any model, passing model data to dynamic models.
     */
    static List<BakedQuad> quadsOf(BakedModel model, @Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData, @Nullable RenderType renderType) {

        if (model instanceof IDynamicBakedModel dynamic) {
            return dynamic.getQuads(state, side, rand, extraData, renderType);
        }
        return model.getQuads(state, side, rand);
    }

    @Override
    default List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {

        return getQuads(state, side, rand, ModelData.EMPTY, null);
    }

    @Override
    default boolean isVanillaAdapter() {

        return false;
    }

    @Override
    default void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Object attachment = blockView instanceof RenderAttachedBlockView view ? view.getBlockEntityRenderAttachment(pos) : null;
        ModelData data = attachment instanceof ModelData modelData ? modelData : ModelData.EMPTY;
        context.fallbackConsumer().accept(new WithData(this, data));
    }

    @Override
    default void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

        context.fallbackConsumer().accept(new WithData(this, ModelData.EMPTY));
    }

    /**
     * Presents a dynamic model with fixed model data as a plain vanilla model.
     */
    record WithData(IDynamicBakedModel model, ModelData data) implements BakedModel {

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {

            return model.getQuads(state, side, rand, data, null);
        }

        @Override
        public boolean useAmbientOcclusion() {

            return model.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {

            return model.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {

            return model.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {

            return model.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {

            return model.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {

            return model.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {

            return model.getOverrides();
        }

    }

}
