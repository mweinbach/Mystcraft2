package cofh.thermalexpansion.render;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.lib.client.model.ModelData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static cofh.lib.util.constants.BlockStatePropertiesCoFH.ACTIVE;
import static cofh.lib.util.constants.BlockStatePropertiesCoFH.FACING_ALL;

/**
 * Thermal Expansion 1.12's apparatus model ({@code TileApparatusBase#getTexture}): the apparatus casing on every side,
 * the face (or the animated active face) on the front in any of the six directions, and a second pass of side
 * configuration overlays (None, orange Output) on the other sides. Items show the casing with the face to the north.
 */
@Environment (EnvType.CLIENT)
public class ApparatusModel extends LegacyBakedModel {

    private static final String TEX = "thermalexpansion:block/";
    private static final int WHITE = 0xFFFFFFFF;

    private final TextureAtlasSprite side;
    private final TextureAtlasSprite face;
    private final TextureAtlasSprite active;
    private final TextureAtlasSprite configNone;
    private final TextureAtlasSprite configOutput;

    public static List<ResourceLocation> sprites(String type) {

        return List.of(new ResourceLocation(TEX + "apparatus/apparatus_side"),
                new ResourceLocation(TEX + "apparatus/apparatus_face_" + type),
                new ResourceLocation(TEX + "apparatus/apparatus_active_" + type),
                new ResourceLocation(TEX + "config/config_none"),
                new ResourceLocation(TEX + "config/config_orange"));
    }

    public static LegacyModels.Factory factory(String type) {

        return (sprites, transforms) -> new ApparatusModel(sprites, transforms, type);
    }

    public ApparatusModel(Function<ResourceLocation, TextureAtlasSprite> sprites, ItemTransforms transforms, String type) {

        super(transforms, sprites.apply(new ResourceLocation(TEX + "apparatus/apparatus_side")));
        side = sprites.apply(new ResourceLocation(TEX + "apparatus/apparatus_side"));
        face = sprites.apply(new ResourceLocation(TEX + "apparatus/apparatus_face_" + type));
        active = sprites.apply(new ResourceLocation(TEX + "apparatus/apparatus_active_" + type));
        configNone = sprites.apply(new ResourceLocation(TEX + "config/config_none"));
        configOutput = sprites.apply(new ResourceLocation(TEX + "config/config_orange"));
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {

        Object attachment = blockView instanceof RenderAttachedBlockView view ? view.getBlockEntityRenderAttachment(pos) : null;
        ModelData data = attachment instanceof ModelData d ? d : ModelData.EMPTY;
        Direction facing = state.hasProperty(FACING_ALL) ? state.getValue(FACING_ALL) : Direction.NORTH;
        boolean isActive = state.hasProperty(ACTIVE) && state.getValue(ACTIVE);
        emitApparatus(context.getEmitter(), facing, isActive, data.get(ModelUtils.SIDES));
    }

    @Override
    protected void emit(QuadEmitter emitter, ModelData data, @Nullable ItemStack stack) {

        emitApparatus(emitter, Direction.NORTH, false, null);
    }

    protected void emitApparatus(QuadEmitter emitter, Direction facing, boolean isActive, @Nullable byte[] sides) {

        for (Direction d : Direction.values()) {
            face(emitter, d, 0, 1, d != facing ? side : isActive ? active : face, cutout(), WHITE);
        }
        if (sides != null) {
            for (Direction d : Direction.values()) {
                if (d == facing) {
                    continue;
                }
                int c = d.get3DDataValue() < sides.length ? sides[d.get3DDataValue()] : 0;
                // Side config ordinals: 2 is Output; anything else draws as None.
                face(emitter, d, 0, 1, c == 2 ? configOutput : configNone, cutout(), WHITE);
            }
        }
    }

}
