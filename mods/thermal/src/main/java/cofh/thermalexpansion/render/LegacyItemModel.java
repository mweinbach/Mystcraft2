package cofh.thermalexpansion.render;

import cofh.lib.fluid.FluidStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.model.ModelVariantProvider;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Layered item models of the Thermal Expansion 1.12 items (1.12 chose a "builtin/generated" variant per stack with a
 * custom mesh definition): each stack gives its layers (sprite and tint) and optionally a fluid drawn through a mask
 * sprite (1.12 {@code ModelReservoir}). Layer combinations are baked on first use with vanilla's generated-item
 * geometry and cached; the transforms are {@code minecraft:item/generated}'s.
 */
@Environment (EnvType.CLIENT)
public final class LegacyItemModel implements BakedModel, FabricBakedModel {

    /** One generated-item layer. */
    public record Layer(ResourceLocation sprite, int color) {

        public Layer(ResourceLocation sprite) {

            this(sprite, 0xFFFFFFFF);
        }

    }

    /** The layers of a stack, its fluid (may be empty) and the mask the fluid is drawn through. */
    public record Look(List<Layer> layers, FluidStack fluid, @Nullable ResourceLocation mask) {

        String key() {

            StringBuilder builder = new StringBuilder();
            for (Layer layer : layers) {
                builder.append(layer.sprite).append('#').append(Integer.toHexString(layer.color)).append(';');
            }
            if (fluid != null && !fluid.isEmpty() && mask != null) {
                builder.append("fluid=").append(net.minecraft.core.Registry.FLUID.getKey(fluid.getFluid())).append(fluid.getTag());
            }
            return builder.toString();
        }

    }

    public interface Looks {

        Look look(ItemStack stack);

    }

    private static final ResourceLocation ITEM_PARENT = new ResourceLocation("minecraft", "item/generated");
    private static final Map<ResourceLocation, Pair<List<ResourceLocation>, Looks>> MODELS = new HashMap<>();
    private static boolean registered;
    private static final float FLUID_DEPTH = 1.002F;

    /** {@code id} is the item registry name; {@code sprites} every sprite its looks may use. */
    public static void register(ResourceLocation id, List<ResourceLocation> sprites, Looks looks) {

        MODELS.put(id, Pair.of(sprites, looks));
        if (!registered) {
            registered = true;
            ModelLoadingRegistry.INSTANCE.registerVariantProvider(manager -> (ModelVariantProvider) (modelId, context) -> {
                if (!"inventory".equals(modelId.getVariant())) {
                    return null;
                }
                Pair<List<ResourceLocation>, Looks> entry = MODELS.get(new ResourceLocation(modelId.getNamespace(), modelId.getPath()));
                return entry == null ? null : new Unbaked(entry.getFirst(), entry.getSecond());
            });
        }
    }

    private final Looks looks;
    private final ItemTransforms transforms;
    private final TextureAtlasSprite particle;
    private final Map<String, List<BakedQuad>[]> cache = new HashMap<>();

    private LegacyItemModel(Looks looks, ItemTransforms transforms, TextureAtlasSprite particle) {

        this.looks = looks;
        this.transforms = transforms;
        this.particle = particle;
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {

        return Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(id);
    }

    /** Quads of a look: [0] the layers (tint index = layer), [1] the fluid. */
    @SuppressWarnings ("unchecked")
    private List<BakedQuad>[] bake(Look look) {

        return cache.computeIfAbsent(look.key(), k -> {
            List<BakedQuad> quads = new ArrayList<>();
            List<BakedQuad> fluidQuads = new ArrayList<>();
            ResourceLocation location = new ResourceLocation("thermalexpansion", "legacy_item");
            for (int i = 0; i < look.layers().size(); i++) {
                TextureAtlasSprite sprite = sprite(look.layers().get(i).sprite());
                for (BlockElement element : new ItemModelGenerator().processFrames(i, "layer" + i, sprite)) {
                    for (Map.Entry<Direction, BlockElementFace> face : element.faces.entrySet()) {
                        quads.add(BlockModel.bakeFace(element, face.getValue(), sprite, face.getKey(), BlockModelRotation.X0_Y0, location));
                    }
                }
            }
            if (look.mask() != null && look.fluid() != null && !look.fluid().isEmpty()) {
                FluidVariant variant = FluidVariant.of(look.fluid().getFluid(), look.fluid().getTag());
                TextureAtlasSprite[] fluidSprites = FluidVariantRendering.getSprites(variant);
                if (fluidSprites != null && fluidSprites.length > 0 && fluidSprites[0] != null) {
                    TextureAtlasSprite mask = sprite(look.mask());
                    ModelState state = new ModelState() {

                        @Override
                        public com.mojang.math.Transformation getRotation() {

                            return new com.mojang.math.Transformation(null, null, new Vector3f(1, 1, FLUID_DEPTH), null);
                        }
                    };
                    for (BlockElement element : maskElements(mask)) {
                        for (Map.Entry<Direction, BlockElementFace> face : element.faces.entrySet()) {
                            fluidQuads.add(BlockModel.bakeFace(element, face.getValue(), fluidSprites[0], face.getKey(), state, location));
                        }
                    }
                }
            }
            return new List[]{quads, fluidQuads};
        });
    }

    /** Front and back faces over the mask's opaque pixels, one element per horizontal run (1.12 ItemTextureQuadConverter). */
    private static List<BlockElement> maskElements(TextureAtlasSprite mask) {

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
                    faces.put(Direction.SOUTH, new BlockElementFace(null, 0, "fluid", new BlockFaceUV(new float[]{u0, v0, u1, v1}, 0)));
                    faces.put(Direction.NORTH, new BlockElementFace(null, 0, "fluid", new BlockFaceUV(new float[]{u1, v0, u0, v1}, 0)));
                    elements.add(new BlockElement(new Vector3f(u0, 16.0F - v1, 7.5F), new Vector3f(u1, 16.0F - v0, 8.5F), faces, null, true));
                    start = -1;
                }
            }
        }
        return elements;
    }

    private static RenderMaterial material;

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Look look = looks.look(stack);
        List<BakedQuad>[] quads = bake(look);
        QuadEmitter emitter = context.getEmitter();
        if (material == null) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            material = renderer == null ? null : renderer.materialFinder().blendMode(0, BlendMode.TRANSLUCENT).find();
        }
        for (BakedQuad quad : quads[0]) {
            int layer = quad.getTintIndex();
            int color = layer >= 0 && layer < look.layers().size() ? look.layers().get(layer).color() : 0xFFFFFFFF;
            emitter.fromVanilla(quad, material, null);
            emitter.spriteColor(0, color, color, color, color);
            emitter.emit();
        }
        if (!quads[1].isEmpty()) {
            FluidVariant variant = FluidVariant.of(look.fluid().getFluid(), look.fluid().getTag());
            int color = 0xFF000000 | FluidVariantRendering.getColor(variant);
            for (BakedQuad quad : quads[1]) {
                emitter.fromVanilla(quad, material, null);
                emitter.spriteColor(0, color, color, color, color);
                emitter.emit();
            }
        }
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

    }

    @Override
    public boolean isVanillaAdapter() {

        return false;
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

        return ItemOverrides.EMPTY;
    }

    private record Unbaked(List<ResourceLocation> sprites, Looks looks) implements UnbakedModel {

        @Override
        public Collection<ResourceLocation> getDependencies() {

            return List.of(ITEM_PARENT);
        }

        @Override
        public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {

            modelGetter.apply(ITEM_PARENT).getMaterials(modelGetter, missingTextureErrors);
            return sprites.stream().map(s -> new Material(TextureAtlas.LOCATION_BLOCKS, s)).toList();
        }

        @Nullable
        @Override
        public BakedModel bake(ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state, ResourceLocation location) {

            ItemTransforms transforms = ItemTransforms.NO_TRANSFORMS;
            if (bakery.getModel(ITEM_PARENT) instanceof BlockModel blockModel) {
                transforms = blockModel.getTransforms();
            }
            return new LegacyItemModel(looks, transforms, spriteGetter.apply(new Material(TextureAtlas.LOCATION_BLOCKS, sprites.get(0))));
        }

    }

}
