package cofh.thermalexpansion.render;

import cofh.lib.client.model.ModelData;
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
 * Thermal Expansion 1.12's {@code BakeryFrame} for the Device Frame item: the frame cube (top, bottom and side frame
 * textures) with the inner frame texture on walls 0.1875 inside, seen through the frame.
 */
@Environment (EnvType.CLIENT)
public class FrameDeviceModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/device/";
    private static final float INSET = 0.1875F;
    private static final int WHITE = 0xFFFFFFFF;

    private final TextureAtlasSprite top;
    private final TextureAtlasSprite bottom;
    private final TextureAtlasSprite side;
    private final TextureAtlasSprite inner;

    public static List<ResourceLocation> sprites() {

        return List.of(new ResourceLocation(TEX + "device_frame_top"), new ResourceLocation(TEX + "device_frame_bottom"),
                new ResourceLocation(TEX + "device_frame_side"), new ResourceLocation(TEX + "device_frame_inner"));
    }

    public FrameDeviceModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "device_frame_side")));
        top = sprites.apply(new ResourceLocation(TEX + "device_frame_top"));
        bottom = sprites.apply(new ResourceLocation(TEX + "device_frame_bottom"));
        side = sprites.apply(new ResourceLocation(TEX + "device_frame_side"));
        inner = sprites.apply(new ResourceLocation(TEX + "device_frame_inner"));
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        for (Direction d : Direction.values()) {
            face(emitter, d, 0, 1, d == Direction.UP ? top : d == Direction.DOWN ? bottom : side, cutout(), WHITE);
            innerWall(emitter, d, INSET, inner, cutout(), WHITE);
        }
    }

}
