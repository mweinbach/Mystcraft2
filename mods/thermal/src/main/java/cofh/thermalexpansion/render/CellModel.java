package cofh.thermalexpansion.render;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.lib.client.model.ModelData;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.ItemBlockCell;
import cofh.thermalexpansion.block.storage.LegacyModelProps;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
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
 * Thermal Expansion 1.12's {@code BakeryCell}: a frame cube with the level's side texture outside and inner walls
 * 0.1875 in, side-configuration overlays (blue receive, orange send), the charge meter on the front, and a glowing
 * redstone core (0.15 - 0.85) seen through the frame. Items show the frame and core only, as in 1.12.
 */
@Environment (EnvType.CLIENT)
public class CellModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/";
    private static final String[] TIERS = {"0", "1", "2", "3", "4", "c"};
    private static final float INSET = 0.1875F;
    private static final int WHITE = 0xFFFFFFFF;

    private final TextureAtlasSprite[] side = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] inner = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] meter = new TextureAtlasSprite[10];
    private final TextureAtlasSprite[] config = new TextureAtlasSprite[3];
    private final TextureAtlasSprite center;
    /** 1.12 {@code BakeryFrame}: Cell Frame items are the frame of their level; empty frames have no core. */
    private final boolean frameOnly;
    private final int frameTier;

    public static List<ResourceLocation> sprites() {

        List<ResourceLocation> list = new ArrayList<>();
        for (String t : TIERS) {
            list.add(new ResourceLocation(TEX + "storage/cell_side_" + t));
            list.add(new ResourceLocation(TEX + "storage/cell_inner_" + t));
        }
        for (int i = 0; i <= 8; i++) {
            list.add(new ResourceLocation(TEX + "storage/cell_meter_" + i));
        }
        list.add(new ResourceLocation(TEX + "storage/cell_meter_c"));
        list.add(new ResourceLocation(TEX + "config/config_none"));
        list.add(new ResourceLocation(TEX + "config/cell_config_blue"));
        list.add(new ResourceLocation(TEX + "config/cell_config_orange"));
        list.add(new ResourceLocation("thermal:block/fluids/redstone_still"));
        return list;
    }

    public CellModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms) {

        this(sprites, transforms, false);
    }

    public static CellModel frame(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms) {

        return new CellModel(sprites, transforms, true, 0);
    }

    /** A Cell Frame item of the given level; {@code filled} frames show the redstone core. */
    public static LegacyModels.Factory frame(int tier, boolean filled) {

        return (sprites, transforms) -> new CellModel(sprites, transforms, !filled, tier);
    }

    private CellModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, boolean frameOnly) {

        this(sprites, transforms, frameOnly, -1);
    }

    private CellModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, boolean frameOnly, int frameTier) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "storage/cell_side_0")));
        for (int i = 0; i < 6; i++) {
            side[i] = sprites.apply(new ResourceLocation(TEX + "storage/cell_side_" + TIERS[i]));
            inner[i] = sprites.apply(new ResourceLocation(TEX + "storage/cell_inner_" + TIERS[i]));
        }
        for (int i = 0; i <= 8; i++) {
            meter[i] = sprites.apply(new ResourceLocation(TEX + "storage/cell_meter_" + i));
        }
        meter[9] = sprites.apply(new ResourceLocation(TEX + "storage/cell_meter_c"));
        config[0] = sprites.apply(new ResourceLocation(TEX + "config/config_none"));
        config[1] = sprites.apply(new ResourceLocation(TEX + "config/cell_config_blue"));
        config[2] = sprites.apply(new ResourceLocation(TEX + "config/cell_config_orange"));
        center = sprites.apply(new ResourceLocation("thermal:block/fluids/redstone_still"));
        this.frameOnly = frameOnly;
        this.frameTier = frameTier;
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        int tier;
        int level;
        byte[] sides = null;
        Direction facing = null;
        if (stack != null && frameTier >= 0) {
            tier = frameTier;
            level = 1;
        } else if (stack != null) {
            tier = Levels.isCreative(stack) ? 5 : Levels.getLevel(stack);
            level = stack.getItem() instanceof ItemBlockCell item && item.getEnergyStored(stack) > 0 ? 1 : 0;
        } else {
            Integer t = data.get(LegacyModelProps.TIER);
            Integer l = data.get(ModelUtils.LEVEL);
            if (t == null) {
                return;
            }
            tier = t;
            level = l == null ? 0 : l;
            sides = data.get(ModelUtils.SIDES);
            facing = data.get(ModelUtils.FACING);
        }
        tier = MathHelper.clamp(tier, 0, 5);
        for (Direction d : Direction.values()) {
            face(emitter, d, 0, 1, side[tier], cutout(), WHITE);
            innerWall(emitter, d, INSET, inner[tier], cutout(), WHITE);
        }
        if (sides != null) {
            for (Direction d : Direction.values()) {
                int config = d.get3DDataValue() < sides.length ? sides[d.get3DDataValue()] : 0;
                face(emitter, d, 0, 1, this.config[config == 1 || config == 2 ? config : 0], cutout(), WHITE);
            }
            if (facing != null) {
                face(emitter, facing, 0, 1, meter[MathHelper.clamp(level, 0, 9)], cutout(), WHITE);
            }
        }
        if (frameOnly) {
            return;
        }
        // The core glows when the cell holds energy (1.12: brightness 160 + 10 per meter step).
        cube(emitter, 0.15F, 0.85F, center, translucent(level > 0), WHITE);
    }

}
