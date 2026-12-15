package cofh.thermalexpansion.render;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.client.model.ModelData;
import cofh.lib.fluid.FluidStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_HORIZONTAL;

/**
 * Thermal Expansion 1.12's {@code BakeryDevice}: the device casing (top, bottom, side) with the device's face (or its
 * active face) on the front, and a second pass of side-configuration overlays (1.12 {@code TETextures.CONFIG}: none,
 * blue input, orange output, open, omni). Devices with a fluid underlay (the Thermal Mediator) draw the coolant's
 * still texture, tinted, under the active face. Items show the casing and face only, as in 1.12.
 */
@Environment (EnvType.CLIENT)
public class DeviceModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/";
    private static final int WHITE = 0xFFFFFFFF;

    private final TextureAtlasSprite top;
    private final TextureAtlasSprite bottom;
    private final TextureAtlasSprite side;
    private final TextureAtlasSprite face;
    private final TextureAtlasSprite active;
    private final TextureAtlasSprite[] config = new TextureAtlasSprite[5];
    private final boolean fluidUnderlay;

    public static List<ResourceLocation> sprites(String type) {

        List<ResourceLocation> list = new ArrayList<>();
        list.add(new ResourceLocation(TEX + "device/device_top"));
        list.add(new ResourceLocation(TEX + "device/device_bottom"));
        list.add(new ResourceLocation(TEX + "device/device_side"));
        list.add(new ResourceLocation(TEX + "device/device_face_" + type));
        list.add(new ResourceLocation(TEX + "device/device_active_" + type));
        for (String c : new String[]{"none", "blue", "orange", "omni", "open"}) {
            list.add(new ResourceLocation(TEX + "config/config_" + c));
        }
        return list;
    }

    public static LegacyModels.Factory factory(String type, boolean fluidUnderlay) {

        return (sprites, transforms) -> new DeviceModel(sprites, transforms, type, fluidUnderlay);
    }

    public DeviceModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, String type, boolean fluidUnderlay) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "device/device_side")));
        top = sprites.apply(new ResourceLocation(TEX + "device/device_top"));
        bottom = sprites.apply(new ResourceLocation(TEX + "device/device_bottom"));
        side = sprites.apply(new ResourceLocation(TEX + "device/device_side"));
        face = sprites.apply(new ResourceLocation(TEX + "device/device_face_" + type));
        active = sprites.apply(new ResourceLocation(TEX + "device/device_active_" + type));
        // Modern side config order: none, input, output, both (1.12 omni), accessible (1.12 open).
        String[] names = {"none", "blue", "orange", "omni", "open"};
        for (int i = 0; i < names.length; ++i) {
            config[i] = sprites.apply(new ResourceLocation(TEX + "config/config_" + names[i]));
        }
        this.fluidUnderlay = fluidUnderlay;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Object attachment = blockView instanceof RenderAttachedBlockView view ? view.getBlockEntityRenderAttachment(pos) : null;
        ModelData data = attachment instanceof ModelData d ? d : ModelData.EMPTY;
        Direction facing = state.hasProperty(FACING_HORIZONTAL) ? state.getValue(FACING_HORIZONTAL) : Direction.NORTH;
        boolean isActive = state.hasProperty(ACTIVE) && state.getValue(ACTIVE);
        emitDevice(context.getEmitter(), facing, isActive, data.get(ModelUtils.SIDES), data.get(ModelUtils.FLUID));
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        emitDevice(emitter, Direction.NORTH, false, null, null);
    }

    protected void emitDevice(QuadEmitter emitter, Direction facing, boolean isActive, @Nullable byte[] sides, @Nullable FluidStack fluid) {

        for (Direction d : Direction.values()) {
            TextureAtlasSprite sprite;
            if (d == Direction.DOWN) {
                sprite = bottom;
            } else if (d == Direction.UP) {
                sprite = top;
            } else if (d != facing) {
                sprite = side;
            } else if (fluidUnderlay && isActive && fluid != null && !fluid.isEmpty()) {
                // 1.12 TileHeatSink: the coolant (tinted) in the solid pass, the active face over it.
                IFluidRenderInfo info = IFluidRenderInfo.of(fluid.getFluid());
                TextureAtlasSprite fluidSprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(info.getStillTexture(fluid));
                int color = 0xFF000000 | info.getTintColor(fluid);
                face(emitter, d, 0, 1, fluidSprite, cutout(), color);
                sprite = active;
            } else {
                sprite = isActive ? active : face;
            }
            face(emitter, d, 0, 1, sprite, cutout(), WHITE);
        }
        if (sides != null) {
            for (Direction d : Direction.values()) {
                if (d == facing) {
                    continue;
                }
                int c = d.get3DDataValue() < sides.length ? sides[d.get3DDataValue()] : 0;
                face(emitter, d, 0, 1, config[c >= 0 && c < config.length ? c : 0], cutout(), WHITE);
            }
        }
    }

}
