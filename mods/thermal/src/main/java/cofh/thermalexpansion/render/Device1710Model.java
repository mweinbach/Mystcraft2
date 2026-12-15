package cofh.thermalexpansion.render;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.lib.client.model.ModelData;
import cofh.thermalexpansion.block.device.BlockDevice1710;
import cofh.thermalexpansion.block.device.TileDevice1710Base;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Function;

/**
 * Thermal Expansion 1.7.10's device rendering ({@code BlockDevice#getIcon} with {@code TileDeviceBase#getTexture}):
 * the device side on every face, the device's face on the front (its animated active face while it works), and the
 * 1.7.10 config overlays (blue input, orange output, open both) on the other faces. Items face south.
 */
@Environment (EnvType.CLIENT)
public class Device1710Model extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/te1710/";
    private static final int WHITE = 0xFFFFFFFF;

    private final TextureAtlasSprite side;
    private final TextureAtlasSprite face;
    private final TextureAtlasSprite active;
    /** Indexed by SideConfig ordinal: none, input, output, both. */
    private final TextureAtlasSprite[] config = new TextureAtlasSprite[4];

    public static List<ResourceLocation> sprites(BlockDevice1710.Type type) {

        return List.of(new ResourceLocation(TEX + "device/device_side"), new ResourceLocation(TEX + "device/device_face_" + type.id),
                new ResourceLocation(TEX + "device/device_active_" + type.id), new ResourceLocation(TEX + "config/config_blue"),
                new ResourceLocation(TEX + "config/config_orange"), new ResourceLocation(TEX + "config/config_open"));
    }

    public static void register(ResourceLocation id, BlockDevice1710.Type type) {

        LegacyModels.register(id, sprites(type), (sprites, transforms) -> new Device1710Model(sprites, transforms, type));
    }

    public Device1710Model(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, BlockDevice1710.Type type) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "device/device_side")));
        side = sprites.apply(new ResourceLocation(TEX + "device/device_side"));
        face = sprites.apply(new ResourceLocation(TEX + "device/device_face_" + type.id));
        active = sprites.apply(new ResourceLocation(TEX + "device/device_active_" + type.id));
        config[1] = sprites.apply(new ResourceLocation(TEX + "config/config_blue"));
        config[2] = sprites.apply(new ResourceLocation(TEX + "config/config_orange"));
        config[3] = sprites.apply(new ResourceLocation(TEX + "config/config_open"));
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        Direction facing = Direction.SOUTH;
        boolean on = false;
        byte[] sides = null;
        if (stack == null) {
            Direction f = data.get(ModelUtils.FACING);
            if (f == null) {
                return;
            }
            facing = f;
            Boolean a = data.get(TileDevice1710Base.ACTIVE);
            on = a != null && a;
            sides = data.get(ModelUtils.SIDES);
        }
        for (Direction d : Direction.values()) {
            if (d == facing) {
                face(emitter, d, 0, 1, on ? active : face, cutout(), WHITE);
                continue;
            }
            face(emitter, d, 0, 1, side, cutout(), WHITE);
            int c = sides != null && d.get3DDataValue() < sides.length ? sides[d.get3DDataValue()] : 0;
            if (c > 0 && c < 4) {
                face(emitter, d, 0, 1, config[c], cutout(), WHITE);
            }
        }
    }

}
