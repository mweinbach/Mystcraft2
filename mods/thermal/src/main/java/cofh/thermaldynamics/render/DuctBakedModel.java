package cofh.thermaldynamics.render;

import cofh.thermaldynamics.block.ItemBlockDuct;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView;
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
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Baked model of every duct block and item: emits 1.12's {@link RenderDuct} geometry, attachments and covers through
 * the Fabric renderer API, reading the block entity's {@link DuctRenderData}. Replaces CCL's block renderer and item
 * bakery.
 */
@Environment (EnvType.CLIENT)
public class DuctBakedModel implements BakedModel, FabricBakedModel {

    private final Duct duct;
    private final ItemTransforms transforms;

    public DuctBakedModel(Duct duct, ItemTransforms transforms) {

        this.duct = duct;
        this.transforms = transforms;
    }

    @Override
    public boolean isVanillaAdapter() {

        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Object attachment = blockView instanceof RenderAttachedBlockView view ? view.getBlockEntityRenderAttachment(pos) : null;
        DuctRenderData data = DuctRenderData.from(attachment);
        if (data == null) {
            return;
        }
        QuadSink sink = new EmitterQuadSink(context.getEmitter());
        Duct ductType = data.duct;
        for (Attachment a : data.attachments) {
            if (a != null) {
                AttachmentRenderer.render(sink, a, blockView, pos);
            }
        }
        for (Cover cover : data.covers) {
            if (cover != null) {
                CoverRenderer.render(context, cover, data, blockView, pos);
            }
        }
        RenderDuct.INSTANCE.renderBase(sink, false, ductType, data.connections, 0.5, 0.5, 0.5, DuctSprites.get(ductType.getBaseTextureLocation(data.baseVariant)));
        RenderDuct.INSTANCE.renderWorldExtra(sink, false, ductType, data.connections, 0.5, 0.5, 0.5);
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Duct ductType = stack.getItem() instanceof ItemBlockDuct item ? item.duct : duct;
        int variant = ductType instanceof DuctItem ? DuctItem.getPathWeightType(stack) : 0;
        QuadSink sink = new EmitterQuadSink(context.getEmitter());
        RenderDuct.INSTANCE.renderBase(sink, true, ductType, RenderDuct.INV_CONNECTIONS, 0.5, 0.5, 0.5, DuctSprites.get(ductType.getBaseTextureLocation(variant)));
        RenderDuct.INSTANCE.renderWorldExtra(sink, true, ductType, RenderDuct.INV_CONNECTIONS, 0.5, 0.5 - 1.0D / 1024.0D, 0.5);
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

        TextureAtlasSprite sprite = DuctSprites.get(duct.getBaseTextureLocation(0));
        if (sprite == null) {
            sprite = DuctSprites.get(duct.getFrameTextureLocation());
        }
        if (sprite == null) {
            sprite = DuctSprites.get(DuctSprites.STRUCTURE_BASE);
        }
        return sprite;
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
