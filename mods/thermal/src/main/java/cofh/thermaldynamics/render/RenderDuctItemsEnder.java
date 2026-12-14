package cofh.thermaldynamics.render;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.duct.item.DuctUnitItemWarp;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.render.model.CCModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Windowed Warp Itemducts (1.12's {@code RenderDuctItemsEnder}). Unpowered they show travelling items like any
 * itemduct; powered, the inside of the duct shows a starfield. 1.12 drew it with Thermal Foundation's starfield shader
 * over the full-fluid duct model, brightened by routing pulses; the port draws the same model with vanilla's end
 * portal render type (the same moving starfield) and keeps the itemduct's routing pulse lines on top.
 */
@Environment (EnvType.CLIENT)
public class RenderDuctItemsEnder extends RenderDuctItems {

    public RenderDuctItemsEnder(BlockEntityRendererProvider.Context context) {

        super(context);
    }

    @Override
    public void render(TileGrid tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        DuctUnitItem duct = tile.getDuct(DuctToken.ITEMS);
        if (duct instanceof DuctUnitItemWarp warp && warp.powered && !duct.getDuctType().opaque) {
            drawEnderStarfield(tile, poseStack, buffers);
        }
        super.render(tile, partialTicks, poseStack, buffers, light, overlay);
    }

    static void drawEnderStarfield(TileGrid tile, PoseStack poseStack, MultiBufferSource buffers) {

        TextureAtlasSprite sprite = DuctSprites.get(DuctSprites.CENTER_LINE);
        if (sprite == null) {
            return;
        }
        // The end portal shader only reads positions; the sprite and colour are ignored.
        QuadSink sink = new VertexConsumerQuadSink(poseStack, buffers.getBuffer(RenderType.endPortal()), 0xF000F0, 0xFFFFFFFF);
        CCModel[] models = RenderDuct.modelFluid[5];
        for (int s = 0; s < 6; s++) {
            BlockDuct.ConnectionType type = tile.getVisualConnectionType(s);
            if (type.renderDuct() && type != BlockDuct.ConnectionType.STRUCTURE_CONNECTION) {
                sink.render(models[s], 0, 0, 0, sprite, 0xFFFFFFFF, false);
            }
        }
        sink.render(models[6], 0, 0, 0, sprite, 0xFFFFFFFF, false);
    }

}
