package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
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
 * Base of the Thermal Expansion 1.12 block models: emits quads through the Fabric renderer API from the block
 * entity's {@link ModelData} (or from the item stack), with helpers for 1.12's layered cubes.
 */
@Environment (EnvType.CLIENT)
public abstract class LegacyBakedModel implements BakedModel, FabricBakedModel {

    private static RenderMaterial cutout;
    private static RenderMaterial translucent;
    private static RenderMaterial translucentEmissive;

    protected final ItemTransforms transforms;
    protected final TextureAtlasSprite particle;

    protected LegacyBakedModel(ItemTransforms transforms, TextureAtlasSprite particle) {

        this.transforms = transforms;
        this.particle = particle;
    }

    protected static RenderMaterial cutout() {

        init();
        return cutout;
    }

    protected static RenderMaterial translucent(boolean emissive) {

        init();
        return emissive ? translucentEmissive : translucent;
    }

    private static void init() {

        if (cutout == null) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer != null) {
                cutout = renderer.materialFinder().blendMode(0, BlendMode.CUTOUT).find();
                translucent = renderer.materialFinder().blendMode(0, BlendMode.TRANSLUCENT).find();
                translucentEmissive = renderer.materialFinder().blendMode(0, BlendMode.TRANSLUCENT).emissive(0, true).disableAo(0, true).disableDiffuse(0, true).find();
            }
        }
    }

    /** One outside face of the box [min, max] (block units, symmetric about the centre). */
    protected static void face(QuadEmitter emitter, Direction face, float min, float max, TextureAtlasSprite sprite, RenderMaterial material, int color) {

        emitter.square(face, min, min, max, max, min);
        finish(emitter, sprite, material, color, min == 0 && max == 1 ? face : null);
    }

    /** The inside wall of side {@code side}, {@code inset} into the block and facing the centre (1.12 back faces). */
    protected static void innerWall(QuadEmitter emitter, Direction side, float inset, TextureAtlasSprite sprite, RenderMaterial material, int color) {

        emitter.square(side.getOpposite(), 0, 0, 1, 1, 1 - inset);
        finish(emitter, sprite, material, color, null);
    }

    private static void finish(QuadEmitter emitter, TextureAtlasSprite sprite, RenderMaterial material, int color, @Nullable Direction cull) {

        emitter.spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV);
        emitter.spriteColor(0, color, color, color, color);
        if (material != null) {
            emitter.material(material);
        }
        emitter.cullFace(cull);
        emitter.emit();
    }

    protected static void cube(QuadEmitter emitter, float min, float max, TextureAtlasSprite sprite, RenderMaterial material, int color) {

        for (Direction d : Direction.values()) {
            face(emitter, d, min, max, sprite, material, color);
        }
    }

    protected abstract void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack);

    @Override
    public boolean isVanillaAdapter() {

        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Object attachment = blockView instanceof RenderAttachedBlockView view ? view.getBlockEntityRenderAttachment(pos) : null;
        if (attachment instanceof ModelData data) {
            emit(context.getEmitter(), data, null);
        }
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

        emit(context.getEmitter(), ModelData.EMPTY, stack);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {

        return Collections.emptyList();
    }

    @Override
    public boolean useAmbientOcclusion() {

        return true;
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

        return particle;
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
