package cofh.thermal.innovation.client.model;

import cofh.core.util.helpers.FluidHelper;
import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.client.model.IGeometryBakingContext;
import cofh.lib.client.model.IGeometryLoader;
import cofh.lib.client.model.IUnbakedGeometry;
import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FluidStack;
import com.google.common.collect.Sets;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Vector3f;
import cofh.core.item.IMultiModeItem;
import cofh.lib.api.item.ICoFHItem;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

import static cofh.lib.util.Constants.BUCKET_VOLUME;
import static cofh.lib.util.constants.ModIds.ID_THERMAL;

/**
 * Item model for the Fluid Reservoir: a mode layer (inactive or active), a frame layer (plain or dyed) and the
 * contained fluid's texture cut to the "fluid_mask" layer.
 * <p>
 * Port: upstream's Forge geometry loader, rebuilt on {@code cofh.core.client.model.FluidReservoirItemModel}'s Fabric
 * baking.
 */
public final class FluidReservoirItemModel implements IUnbakedGeometry<FluidReservoirItemModel> {

    // Depth offset to prevent Z-fighting
    private static final float FLUID_DEPTH_SCALE = 1.002F;
    private static final int MAX_LIGHT = 0x00F000F0;

    @Nonnull
    private final FluidStack fluidStack;

    private final int mode;
    private final boolean active;
    private final boolean color;

    public FluidReservoirItemModel(FluidStack fluidStack, int mode, boolean active, boolean color) {

        this.fluidStack = fluidStack;
        this.mode = mode;
        this.active = active;
        this.color = color;
    }

    public FluidReservoirItemModel withProperties(FluidStack newFluid, int mode, boolean active, boolean color) {

        return new FluidReservoirItemModel(newFluid, mode, active, color);
    }

    private static Material material(IGeometryBakingContext context, String... names) {

        for (String name : names) {
            if (context.hasMaterial(name)) {
                return context.getMaterialFor(name);
            }
        }
        return null;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides, ResourceLocation modelLocation) {

        Material particleLocation = material(context, "particle");
        Material fluidMaskLocation = material(context, "fluid_mask");
        Material modeLocation = material(context, (active ? "active_" : "mode_") + (mode % 2));
        Material baseLocation = material(context, (color ? "color_" : "base_") + (mode % 2));

        Fluid fluid = fluidStack.getFluid();

        TextureAtlasSprite fluidSprite = fluid != Fluids.EMPTY ? spriteGetter.apply(new Material(TextureAtlas.LOCATION_BLOCKS, IFluidRenderInfo.of(fluid).getStillTexture(fluidStack))) : null;
        TextureAtlasSprite particleSprite = particleLocation != null ? spriteGetter.apply(particleLocation) : null;
        if (particleSprite == null) {
            particleSprite = fluidSprite != null ? fluidSprite : baseLocation != null ? spriteGetter.apply(baseLocation) : null;
        }
        List<BakedQuad> quads = new ArrayList<>();
        List<BakedQuad> glowing = new ArrayList<>();

        if (modeLocation != null) {
            TextureAtlasSprite modeSprite = spriteGetter.apply(modeLocation);
            for (BlockElement element : itemElements(0, modeSprite)) {
                bakeElement(element, modeSprite, modelState, modelLocation, quads);
            }
        }
        if (baseLocation != null) {
            TextureAtlasSprite baseSprite = spriteGetter.apply(baseLocation);
            for (BlockElement element : itemElements(1, baseSprite)) {
                bakeElement(element, baseSprite, modelState, modelLocation, quads);
            }
        }
        if (fluidMaskLocation != null && fluidSprite != null) {
            TextureAtlasSprite templateSprite = spriteGetter.apply(fluidMaskLocation);
            if (templateSprite != null) {
                ModelState fluidState = new FluidLayerState(modelState);
                boolean unlit = FluidAttributes.isCoFH(fluid) ? FluidAttributes.of(fluid).getLightLevel() > 0 : fluid.defaultFluidState().createLegacyBlock().getLightEmission() > 0;
                for (BlockElement element : maskElements(2, templateSprite)) {
                    bakeElement(element, fluidSprite, fluidState, modelLocation, unlit ? glowing : quads);
                }
            }
        }
        ItemOverrides handler = new ContainedFluidOverrideHandler(bakery, context, this);
        return new Baked(quads, glowing, particleSprite, context.getItemTransforms(), handler);
    }

    private static void bakeElement(BlockElement element, TextureAtlasSprite sprite, ModelState state, ResourceLocation location, List<BakedQuad> out) {

        for (Map.Entry<Direction, BlockElementFace> face : element.faces.entrySet()) {
            out.add(BlockModel.bakeFace(element, face.getValue(), sprite, face.getKey(), state, location));
        }
    }

    /**
     * Vanilla's generated-item elements for one layer (front, back and edge faces).
     */
    private static List<BlockElement> itemElements(int layer, TextureAtlasSprite sprite) {

        return new ItemModelGenerator().processFrames(layer, "layer" + layer, sprite);
    }

    /**
     * Front and back faces covering only the opaque pixels of the mask, one element per horizontal run of pixels.
     */
    private static List<BlockElement> maskElements(int tintIndex, TextureAtlasSprite mask) {

        List<BlockElement> elements = new ArrayList<>();
        int width = mask.getWidth();
        int height = mask.getHeight();
        float xScale = 16.0F / width;
        float yScale = 16.0F / height;
        for (int y = 0; y < height; ++y) {
            int start = -1;
            for (int x = 0; x <= width; ++x) {
                boolean opaque = x < width && !mask.isTransparent(0, x, y);
                if (opaque && start < 0) {
                    start = x;
                } else if (!opaque && start >= 0) {
                    float u0 = start * xScale;
                    float u1 = x * xScale;
                    float v0 = y * yScale;
                    float v1 = (y + 1) * yScale;
                    Map<Direction, BlockElementFace> faces = new EnumMap<>(Direction.class);
                    faces.put(Direction.SOUTH, new BlockElementFace(null, tintIndex, "layer" + tintIndex, new BlockFaceUV(new float[]{u0, v0, u1, v1}, 0)));
                    faces.put(Direction.NORTH, new BlockElementFace(null, tintIndex, "layer" + tintIndex, new BlockFaceUV(new float[]{u1, v0, u0, v1}, 0)));
                    elements.add(new BlockElement(new Vector3f(u0, 16.0F - v1, 7.5F), new Vector3f(u1, 16.0F - v0, 8.5F), faces, null, true));
                    start = -1;
                }
            }
        }
        return elements;
    }

    @Override
    public Collection<Material> getMaterials(IGeometryBakingContext owner, Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

        Set<Material> texs = Sets.newHashSet();
        for (String name : new String[]{"particle", "fluid_mask", "base_0", "base_1", "color_0", "color_1", "mode_0", "mode_1", "active_0", "active_1"}) {
            if (owner.hasMaterial(name)) {
                texs.add(owner.getMaterialFor(name));
            }
        }
        return texs;
    }

    public static class Loader implements IGeometryLoader<FluidReservoirItemModel> {

        @Override
        public FluidReservoirItemModel read(JsonObject jsonObject, JsonDeserializationContext deserializationContext) {

            FluidStack stack = FluidStack.EMPTY;
            if (jsonObject.has("fluid")) {
                ResourceLocation fluidName = new ResourceLocation(jsonObject.get("fluid").getAsString());
                Fluid fluid = Registry.FLUID.get(fluidName);
                if (fluid != Fluids.EMPTY) {
                    stack = new FluidStack(fluid, BUCKET_VOLUME);
                }
            }
            // create new model with correct liquid
            return new FluidReservoirItemModel(stack, 0, false, false);
        }

    }

    /**
     * Pushes the fluid layer slightly outwards so it does not Z-fight with the base layer.
     */
    private record FluidLayerState(ModelState parent) implements ModelState {

        @Override
        public com.mojang.math.Transformation getRotation() {

            return parent.getRotation().compose(new com.mojang.math.Transformation(null, null, new Vector3f(1, 1, FLUID_DEPTH_SCALE), null));
        }

        @Override
        public boolean isUvLocked() {

            return parent.isUvLocked();
        }

    }

    private static final class Baked implements BakedModel, FabricBakedModel {

        private final List<BakedQuad> quads;
        private final List<BakedQuad> glowing;
        private final List<BakedQuad> all;
        private final TextureAtlasSprite particle;
        private final ItemTransforms transforms;
        private final ItemOverrides overrides;

        Baked(List<BakedQuad> quads, List<BakedQuad> glowing, TextureAtlasSprite particle, ItemTransforms transforms, ItemOverrides overrides) {

            this.quads = quads;
            this.glowing = glowing;
            this.all = new ArrayList<>(quads);
            this.all.addAll(glowing);
            this.particle = particle;
            this.transforms = transforms;
            this.overrides = overrides;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {

            return side == null ? all : Collections.emptyList();
        }

        @Override
        public boolean isVanillaAdapter() {

            return glowing.isEmpty() || RendererAccess.INSTANCE.getRenderer() == null;
        }

        @Override
        public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

            context.fallbackConsumer().accept(this);
        }

        @Override
        public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            var material = renderer.materialFinder().find();
            QuadEmitter emitter = context.getEmitter();
            for (BakedQuad quad : quads) {
                emitter.fromVanilla(quad, material, null);
                emitter.emit();
            }
            for (BakedQuad quad : glowing) {
                emitter.fromVanilla(quad, material, null);
                emitter.lightmap(MAX_LIGHT, MAX_LIGHT, MAX_LIGHT, MAX_LIGHT);
                emitter.emit();
            }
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

            return particle;
        }

        @Override
        public ItemTransforms getTransforms() {

            return transforms;
        }

        @Override
        public ItemOverrides getOverrides() {

            return overrides;
        }

    }

    private static final class ContainedFluidOverrideHandler extends ItemOverrides {

        private final Map<List<Integer>, BakedModel> cache = new Object2ObjectOpenHashMap<>(); // contains all the baked models since they'll never change
        private final ModelBakery bakery;
        private final IGeometryBakingContext owner;
        private final FluidReservoirItemModel parent;

        private ContainedFluidOverrideHandler(ModelBakery bakery, IGeometryBakingContext owner, FluidReservoirItemModel parent) {

            this.bakery = bakery;
            this.owner = owner;
            this.parent = parent;
        }

        @Override
        public BakedModel resolve(BakedModel originalModel, ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity entity, int seed) {

            FluidStack fluidStack = FluidHelper.getFluidContainedInItem(stack).orElse(FluidStack.EMPTY);
            int mode = ((IMultiModeItem) stack.getItem()).getMode(stack);
            boolean active = ((ICoFHItem) stack.getItem()).isActive(stack);

            CompoundTag nbt = stack.getTagElement("display");
            boolean color = nbt != null && nbt.contains("color", 99);

            List<Integer> key = Arrays.asList(FluidHelper.fluidHashcode(fluidStack), mode, active ? 1 : 0, color ? 1 : 0);
            BakedModel cached = cache.get(key);
            if (cached == null) {
                FluidReservoirItemModel unbaked = this.parent.withProperties(fluidStack, mode, active, color);
                cached = unbaked.bake(owner, bakery, Material::sprite, BlockModelRotation.X0_Y0, this, new ResourceLocation(ID_THERMAL, "fluid_reservoir_override"));
                cache.put(key, cached);
            }
            return cached;
        }

    }

}
