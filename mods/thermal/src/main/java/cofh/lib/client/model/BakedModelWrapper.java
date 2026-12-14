package cofh.lib.client.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Delegates everything to a wrapped model; subclasses add quads.
 */
public abstract class BakedModelWrapper<T extends BakedModel> implements IDynamicBakedModel {

    protected final T originalModel;

    public BakedModelWrapper(T originalModel) {

        this.originalModel = originalModel;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData, @Nullable RenderType renderType) {

        if (originalModel instanceof IDynamicBakedModel dynamic) {
            return dynamic.getQuads(state, side, rand, extraData, renderType);
        }
        return originalModel.getQuads(state, side, rand);
    }

    @Override
    public boolean useAmbientOcclusion() {

        return originalModel.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {

        return originalModel.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {

        return originalModel.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {

        return originalModel.isCustomRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {

        return originalModel.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {

        return originalModel.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {

        return originalModel.getOverrides();
    }

}
