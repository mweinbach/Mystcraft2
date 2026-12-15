package cofh.thermalexpansion.render;

import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.fluid.FluidStack;
import cofh.thermalexpansion.item.ItemFlorb;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.model.ModelResourceProvider;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.12's {@code ModelFlorb}: the Florb item (a generated model of {@code florb_standard} or
 * {@code florb_magmatic}) with the held fluid's still texture, tinted, on the pixels of {@code florb_mask}, front and
 * back, just outside the base layer (1.12: 7.498 and 8.502 sixteenths) - 1.12's {@code ItemTextureQuadConverter}.
 */
@Environment (EnvType.CLIENT)
public final class FlorbModel implements BakedModel, FabricBakedModel {

    private static final ResourceLocation MASK = new ResourceLocation("thermalexpansion", "item/florb/florb_mask");
    private static final float NORTH_Z_FLUID = 7.498F / 16F;
    private static final float SOUTH_Z_FLUID = 8.502F / 16F;

    private final BakedModel base;
    private final TextureAtlasSprite mask;

    private FlorbModel(BakedModel base, TextureAtlasSprite mask) {

        this.base = base;
        this.mask = mask;
    }

    /** {@code thermalexpansion:item/<florb>} is this model around {@code thermalexpansion:item/<florb>_base}. */
    public static void register(String... florbs) {

        ModelLoadingRegistry.INSTANCE.registerResourceProvider(manager -> (ModelResourceProvider) (id, context) -> {
            for (String florb : florbs) {
                if (id.getNamespace().equals("thermalexpansion") && id.getPath().equals("item/" + florb)) {
                    return new Unbaked(new ResourceLocation("thermalexpansion", "item/" + florb + "_base"));
                }
            }
            return null;
        });
    }

    private record Unbaked(ResourceLocation baseId) implements UnbakedModel {

        @Override
        public Collection<ResourceLocation> getDependencies() {

            return List.of(baseId);
        }

        @Override
        public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

            List<Material> materials = new java.util.ArrayList<>(modelGetter.apply(baseId).getMaterials(modelGetter, missingTextureErrors));
            materials.add(new Material(TextureAtlas.LOCATION_BLOCKS, MASK));
            return materials;
        }

        @Nullable
        @Override
        public BakedModel bake(ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state, ResourceLocation location) {

            BakedModel baseModel = bakery.bake(baseId, state);
            return new FlorbModel(baseModel, spriteGetter.apply(new Material(TextureAtlas.LOCATION_BLOCKS, MASK)));
        }

    }

    @Override
    public boolean isVanillaAdapter() {

        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

        context.fallbackConsumer().accept(base);
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

        context.fallbackConsumer().accept(base);
        Fluid fluid = ItemFlorb.getFluidType(stack);
        if (fluid == null) {
            return;
        }
        FluidStack fluidStack = new FluidStack(fluid, 1000);
        IFluidRenderInfo info = IFluidRenderInfo.of(fluid);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(info.getStillTexture(fluidStack));
        int color = 0xFF000000 | info.getTintColor(fluidStack);
        QuadEmitter emitter = context.getEmitter();
        int width = mask.getWidth();
        int height = mask.getHeight();
        for (int y = 0; y < height; ++y) {
            int start = -1;
            for (int x = 0; x <= width; ++x) {
                boolean opaque = x < width && !mask.isTransparent(0, x, y);
                if (opaque && start < 0) {
                    start = x;
                } else if (!opaque && start >= 0) {
                    float x0 = (float) start / width;
                    float x1 = (float) x / width;
                    float top = 1.0F - (float) y / height;
                    float bottom = 1.0F - (float) (y + 1) / height;
                    emitter.square(Direction.SOUTH, x0, bottom, x1, top, 1.0F - SOUTH_Z_FLUID);
                    finish(emitter, sprite, color);
                    emitter.square(Direction.NORTH, 1.0F - x1, bottom, 1.0F - x0, top, NORTH_Z_FLUID);
                    finish(emitter, sprite, color);
                    start = -1;
                }
            }
        }
    }

    private static void finish(QuadEmitter emitter, TextureAtlasSprite sprite, int color) {

        emitter.spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV);
        emitter.spriteColor(0, color, color, color, color);
        emitter.emit();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {

        return base.getQuads(state, side, random);
    }

    @Override
    public boolean useAmbientOcclusion() {

        return false;
    }

    @Override
    public boolean isGui3d() {

        return false;
    }

    @Override
    public boolean usesBlockLight() {

        return false;
    }

    @Override
    public boolean isCustomRenderer() {

        return false;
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

        return ItemOverrides.EMPTY;
    }

}
