package cofh.thermalexpansion.render;

import cofh.thermalexpansion.block.storage.TileCache;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix3f;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Thermal Expansion 1.12's {@code RenderCache}: the stored item drawn flat (as in an inventory) on the cache's front,
 * half a block wide and centred 3/32 above the middle (CoFH Core's {@code renderItemOnBlockSide}), and a small Lock in
 * the front's lower right corner while the cache is locked. 1.12 showed no count; the meter on the front shows the fill.
 */
@Environment (EnvType.CLIENT)
public class RenderCache implements BlockEntityRenderer<TileCache> {

    private static ItemStack lock;

    public RenderCache(BlockEntityRendererProvider.Context context) {

    }

    private static ItemStack lock() {

        if (lock == null) {
            lock = new ItemStack(Registry.ITEM.get(new ResourceLocation("thermal", "lock")));
        }
        return lock;
    }

    @Override
    public void render(TileCache tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        ItemStack stored = tile.getStoredInstance();
        if (stored.isEmpty() || tile.getLevel() == null) {
            return;
        }
        Direction facing = tile.getFacing();
        int faceLight = LevelRenderer.getLightColor(tile.getLevel(), tile.getBlockPos().relative(facing));
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Vector3f.YP.rotationDegrees(-facing.toYRot()));
        poseStack.translate(-0.5, -0.5, -0.5);
        renderFlat(stored, 0.5, 0.59375, 0.5, poseStack, buffers, faceLight, (int) tile.getBlockPos().asLong());
        if (tile.isLocked()) {
            renderFlat(lock(), 0.875, 0.125, 0.125, poseStack, buffers, faceLight, 0);
        }
        poseStack.popPose();
    }

    /** An item as drawn in a GUI, flattened onto the south face of the (rotated) block at (u, v), {@code size} wide. */
    static void renderFlat(ItemStack stack, double u, double v, double size, PoseStack poseStack, MultiBufferSource buffers, int light, int seed) {

        poseStack.pushPose();
        poseStack.translate(u, v, 1.0 + 1 / 512.0);
        Matrix3f normal = poseStack.last().normal().copy();
        poseStack.scale((float) size, (float) size, 0.0005F);
        poseStack.last().normal().load(normal);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemTransforms.TransformType.GUI, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, seed);
        poseStack.popPose();
    }

}
