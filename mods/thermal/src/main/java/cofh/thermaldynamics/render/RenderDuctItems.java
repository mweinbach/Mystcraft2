package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.item.DuctUnitItem;
import cofh.thermaldynamics.duct.item.TravelingItem;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import com.google.common.collect.Iterators;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

import java.util.Iterator;

/**
 * Items travelling through windowed itemducts and the routing "center line" pulse (1.12's {@code RenderDuctItems}).
 * Items are drawn with the ground transform, spinning as 1.12's {@code EntityItem} render did.
 */
@Environment (EnvType.CLIENT)
public class RenderDuctItems implements BlockEntityRenderer<TileGrid> {

    static final int ITEMS_TO_RENDER_PER_DUCT = 16;
    static final float ITEM_RENDER_SCALE = 0.7F;
    static final float SPIN_PER_TICK = 0.026175F * 180F / (float) Math.PI;

    private final ItemRenderer itemRenderer;

    public RenderDuctItems(BlockEntityRendererProvider.Context context) {

        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(TileGrid tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        DuctUnitItem duct = tile.getDuct(DuctToken.ITEMS);
        if (duct == null || duct.getDuctType().opaque) {
            return;
        }
        if (!(duct.myItems.isEmpty() && duct.itemsToAdd.isEmpty())) {
            renderTravelingItems(Iterators.concat(duct.itemsToAdd.iterator(), duct.myItems.iterator()), duct, tile, partialTicks, poseStack, buffers, light);
        }
        if (duct.centerLine > 0) {
            TextureAtlasSprite sprite = DuctSprites.get(DuctSprites.CENTER_LINE);
            if (sprite == null) {
                return;
            }
            QuadSink sink = new VertexConsumerQuadSink(poseStack, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), 0xF000F0, 0xFFFFFFFF);
            for (int s = 0; s < 6; s++) {
                if (tile.getVisualConnectionType(s).renderDuct() && duct.centerLineSub[s] != 0) {
                    sink.render(RenderDuct.modelLine[s], 0, 0, 0, sprite, alpha(duct.centerLineSub[s], partialTicks), true);
                } else {
                    sink.render(RenderDuct.modelLineCenter, s * 4, s * 4 + 4, 0, 0, 0, sprite, alpha(duct.centerLine, partialTicks), true);
                }
            }
        }
    }

    static int alpha(int centerLine, float frame) {

        int alpha = (int) Math.min(80, 0.7 * ((centerLine - frame) * 255.0) / DuctUnitItem.MAX_CENTER_LINE);
        return (Math.max(0, alpha) << 24) | 0xFFFFFF;
    }

    void renderTravelingItems(Iterator<TravelingItem> items, DuctUnitItem duct, TileGrid tile, float frame, PoseStack poseStack, MultiBufferSource buffers, int light) {

        long time = tile.getLevel() == null ? 0 : tile.getLevel().getGameTime();
        float spin = (time + frame) * SPIN_PER_TICK;
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        for (int i = 0; items.hasNext() && i < ITEMS_TO_RENDER_PER_DUCT; i++) {
            TravelingItem renderItem = items.next();
            if (renderItem == null || renderItem.stack.isEmpty()) {
                continue;
            }
            double v = (renderItem.progress + frame * renderItem.step) / duct.getDuctLength() - 0.5;
            if (renderItem.shouldDie && v > 0) {
                continue;
            }
            Direction face = Direction.from3DDataValue(v < 0 ? renderItem.oldDirection : renderItem.direction);
            poseStack.pushPose();
            poseStack.translate(face.getStepX() * v, face.getStepY() * v - 0.1, face.getStepZ() * v);
            poseStack.scale(ITEM_RENDER_SCALE, ITEM_RENDER_SCALE, ITEM_RENDER_SCALE);
            poseStack.mulPose(Vector3f.YP.rotationDegrees(spin));
            ItemStack stack = renderItem.stack.copy();
            stack.setCount(1);
            itemRenderer.renderStatic(stack, ItemTransforms.TransformType.GROUND, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, 0);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

}
