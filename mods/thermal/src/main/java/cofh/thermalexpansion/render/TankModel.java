package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.ItemBlockTank;
import cofh.thermalexpansion.block.storage.StorageModelProps;
import cofh.thermalexpansion.block.storage.TileTank;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Thermal Expansion 1.12's {@code BakeryTank}: a 12x16x12 frame (cutout) with its inside walls 1/16 in, the bottom and
 * side textures showing the auto-output mode, the lock overlay on the sides, and the fluid (translucent) as a box from
 * 1/16 to 15/16 high, 3/16 in from the sides, at one of 100 levels (always full for a creative tank; a gas fills the box
 * and fades with its amount).
 */
@Environment (EnvType.CLIENT)
public class TankModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/storage/";
    private static final String[] TIERS = {"0", "1", "2", "3", "4", "c"};
    private static final int WHITE = 0xFFFFFFFF;
    private static final float MIN = 2 / 16F;
    private static final float MAX = 14 / 16F;
    private static final float INSET = 1 / 16F;
    private static final float OFFSET = 1 / 1024F;

    private final TextureAtlasSprite[][] bottom = new TextureAtlasSprite[2][6];
    private final TextureAtlasSprite[][] side = new TextureAtlasSprite[2][6];
    private final TextureAtlasSprite[] top = new TextureAtlasSprite[6];
    private final TextureAtlasSprite lock;

    public static List<ResourceLocation> sprites() {

        List<ResourceLocation> list = new ArrayList<>();
        for (String t : TIERS) {
            for (int mode = 0; mode < 2; mode++) {
                list.add(new ResourceLocation(TEX + "tank_bottom_" + mode + "_" + t));
                list.add(new ResourceLocation(TEX + "tank_side_" + mode + "_" + t));
            }
            list.add(new ResourceLocation(TEX + "tank_top_" + t));
        }
        list.add(new ResourceLocation(TEX + "tank_side_lock"));
        return list;
    }

    public TankModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "tank_top_0")));
        for (int i = 0; i < 6; i++) {
            for (int mode = 0; mode < 2; mode++) {
                bottom[mode][i] = sprites.apply(new ResourceLocation(TEX + "tank_bottom_" + mode + "_" + TIERS[i]));
                side[mode][i] = sprites.apply(new ResourceLocation(TEX + "tank_side_" + mode + "_" + TIERS[i]));
            }
            top[i] = sprites.apply(new ResourceLocation(TEX + "tank_top_" + TIERS[i]));
        }
        lock = sprites.apply(new ResourceLocation(TEX + "tank_side_lock"));
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        int tier;
        int mode = 0;
        boolean locked = false;
        boolean creative;
        int capacity;
        FluidStack fluid;
        if (stack != null) {
            creative = Levels.isCreative(stack);
            tier = creative ? 5 : Levels.getLevel(stack);
            ItemBlockTank item = (ItemBlockTank) stack.getItem();
            fluid = item.getFluid(stack);
            capacity = item.getCapacity(stack);
        } else {
            Integer t = data.get(cofh.thermalexpansion.block.storage.LegacyModelProps.TIER);
            StorageModelProps.TankState state = data.get(StorageModelProps.TANK);
            if (t == null || state == null) {
                return;
            }
            tier = t;
            creative = state.creative();
            mode = state.output() ? 1 : 0;
            locked = state.lock();
            fluid = state.fluid();
            capacity = state.capacity();
        }
        tier = MathHelper.clamp(tier, 0, 5);
        RenderMaterial cutout = cutout();
        // Frame: outside faces, then the inside walls 1/16 in (1.12 generateBackface + inset).
        for (Direction d : Direction.values()) {
            TextureAtlasSprite sprite = d == Direction.DOWN ? bottom[mode][tier] : d == Direction.UP ? top[tier] : side[mode][tier];
            if (d.getAxis() == Direction.Axis.Y) {
                quad(emitter, d, MIN, MIN, MAX, MAX, 0, sprite, cutout, WHITE, d);
                quad(emitter, d.getOpposite(), MIN, MIN, MAX, MAX, 1 - INSET, sprite, cutout, WHITE, null);
            } else {
                quad(emitter, d, MIN, 0, MAX, 1, MIN, sprite, cutout, WHITE, null);
                quad(emitter, d.getOpposite(), MIN, 0, MAX, 1, 1 - MIN - INSET, sprite, cutout, WHITE, null);
                if (locked) {
                    quad(emitter, d, MIN, 0, MAX, 1, MIN - OFFSET, lock, cutout, WHITE, null);
                }
            }
        }
        renderFluid(emitter, fluid, capacity, creative);
    }

    /** 1.12 {@code renderFluid}. */
    protected void renderFluid(QuadEmitter emitter, FluidStack fluid, int capacity, boolean creative) {

        if (fluid == null || fluid.isEmpty() || capacity <= 0) {
            return;
        }
        FluidVariant variant = FluidVariant.of(fluid.getFluid(), fluid.getTag());
        TextureAtlasSprite[] sprites = FluidVariantRendering.getSprites(variant);
        if (sprites == null || sprites.length == 0 || sprites[0] == null) {
            return;
        }
        int color = FluidVariantRendering.getColor(variant) & 0xFFFFFF;
        int alpha = 0xFF;
        int fluidLevel = TileTank.RENDER_LEVELS - 1;
        if (FluidVariantAttributes.isLighterThanAir(variant)) {
            alpha = creative ? 224 : 32 + Math.max(192 * fluid.getAmount() / capacity, 192);
        } else if (!creative) {
            fluidLevel = (int) Math.min(TileTank.RENDER_LEVELS - 1, (long) fluid.getAmount() * TileTank.RENDER_LEVELS / capacity);
        }
        float minXZ = 0.1875F - OFFSET;
        float maxXZ = 0.8125F + OFFSET;
        float minY = 0.0625F - OFFSET;
        float maxY = 1 - minY;
        float yLevel = minY + (maxY - minY) / TileTank.RENDER_LEVELS * (fluidLevel + 1);
        int argb = Math.min(alpha, 255) << 24 | color;
        RenderMaterial material = translucent(false);
        TextureAtlasSprite sprite = sprites[0];
        quad(emitter, Direction.UP, minXZ, minXZ, maxXZ, maxXZ, 1 - yLevel, sprite, material, argb, null);
        quad(emitter, Direction.DOWN, minXZ, minXZ, maxXZ, maxXZ, minY, sprite, material, argb, null);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            quad(emitter, d, minXZ, minY, maxXZ, yLevel, minXZ, sprite, material, argb, null);
        }
    }

    /** One quad of {@code face} spanning [left, right] x [bottom, top] at {@code depth} in from the block face. */
    protected static void quad(QuadEmitter emitter, Direction face, float left, float bottom, float right, float top, float depth, TextureAtlasSprite sprite, RenderMaterial material, int color, @Nullable Direction cull) {

        emitter.square(face, left, bottom, right, top, depth);
        emitter.spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV);
        emitter.spriteColor(0, color, color, color, color);
        if (material != null) {
            emitter.material(material);
        }
        emitter.cullFace(cull);
        emitter.emit();
    }

}
