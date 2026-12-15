package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.LegacyModelProps;
import cofh.thermalexpansion.block.storage.StorageModelProps;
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
 * Thermal Expansion 1.12's {@code BakeryCache}: a cube with the level's bottom, top, side and front textures, and the
 * fill meter (cutout) over the front. The stored item is drawn on the front by {@link RenderCache}.
 */
@Environment (EnvType.CLIENT)
public class CacheModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/storage/";
    private static final String[] TIERS = {"0", "1", "2", "3", "4", "c"};
    private static final int WHITE = 0xFFFFFFFF;

    private final TextureAtlasSprite[] bottom = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] top = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] side = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] face = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] meter = new TextureAtlasSprite[10];

    public static List<ResourceLocation> sprites() {

        List<ResourceLocation> list = new ArrayList<>();
        for (String t : TIERS) {
            for (String part : new String[]{"bottom", "top", "side", "face"}) {
                list.add(new ResourceLocation(TEX + "cache_" + part + "_" + t));
            }
        }
        for (int i = 0; i <= 8; i++) {
            list.add(new ResourceLocation(TEX + "cache_meter_" + i));
        }
        list.add(new ResourceLocation(TEX + "cache_meter_c"));
        return list;
    }

    public CacheModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "cache_top_0")));
        for (int i = 0; i < 6; i++) {
            bottom[i] = sprites.apply(new ResourceLocation(TEX + "cache_bottom_" + TIERS[i]));
            top[i] = sprites.apply(new ResourceLocation(TEX + "cache_top_" + TIERS[i]));
            side[i] = sprites.apply(new ResourceLocation(TEX + "cache_side_" + TIERS[i]));
            face[i] = sprites.apply(new ResourceLocation(TEX + "cache_face_" + TIERS[i]));
        }
        for (int i = 0; i <= 8; i++) {
            meter[i] = sprites.apply(new ResourceLocation(TEX + "cache_meter_" + i));
        }
        meter[9] = sprites.apply(new ResourceLocation(TEX + "cache_meter_c"));
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        int tier;
        Direction facing = Direction.NORTH;
        int level = -1;
        if (stack != null) {
            tier = Levels.isCreative(stack) ? 5 : Levels.getLevel(stack);
        } else {
            Integer t = data.get(LegacyModelProps.TIER);
            StorageModelProps.CacheState state = data.get(StorageModelProps.CACHE);
            if (t == null || state == null) {
                return;
            }
            tier = t;
            facing = state.facing();
            level = state.meter();
        }
        tier = MathHelper.clamp(tier, 0, 5);
        for (Direction d : Direction.values()) {
            TextureAtlasSprite sprite = d == Direction.DOWN ? bottom[tier] : d == Direction.UP ? top[tier] : d == facing ? face[tier] : side[tier];
            face(emitter, d, 0, 1, sprite, cutout(), WHITE);
        }
        if (level >= 0) {
            face(emitter, facing, 0, 1, meter[MathHelper.clamp(level, 0, 9)], cutout(), WHITE);
        }
    }

}
