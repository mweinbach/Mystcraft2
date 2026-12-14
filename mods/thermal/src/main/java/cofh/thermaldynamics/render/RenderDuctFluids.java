package cofh.thermaldynamics.render;

import cofh.lib.fluid.FluidStack;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.render.model.CCModel;
import cofh.thermaldynamics.util.FluidHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * The fluid inside windowed Fluiducts, at one of six fill levels (1.12's {@code RenderDuctFluids} and
 * {@code RenderDuct#renderFluid}). Gases fill the duct and get more opaque as the level rises.
 */
@Environment (EnvType.CLIENT)
public class RenderDuctFluids implements BlockEntityRenderer<TileGrid> {

    public RenderDuctFluids(BlockEntityRendererProvider.Context context) {

    }

    @Override
    public void render(TileGrid tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        DuctUnitFluid fluid = tile.getDuct(DuctToken.FLUID);
        if (fluid == null || fluid.isOpaque()) {
            return;
        }
        FluidStack stack = fluid.myRenderFluid;
        int level = fluid.getRenderFluidLevel();
        if (stack == null || stack.isEmpty() || level <= 0) {
            return;
        }
        TextureAtlasSprite sprite = FluidVariantRendering.getSprite(stack.variant());
        if (sprite == null) {
            return;
        }
        int color = FluidVariantRendering.getColor(stack.variant(), tile.getLevel(), tile.getBlockPos()) | 0xFF000000;
        if (FluidHelper.isGaseous(stack)) {
            color = (color & 0x00FFFFFF) | (Math.min(255, 32 + 32 * level) << 24);
            level = 6;
        }
        int luminosity = FluidHelper.getFluidLuminosity(stack);
        int packedLight = Math.max(light & 0xFFFF, luminosity << 4) | (light & 0xFFFF0000);
        QuadSink sink = new VertexConsumerQuadSink(poseStack, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), packedLight, 0xFFFFFFFF);
        int[] connection = fluid.getRenderFluidConnections();

        if (level < 6) {
            CCModel[] models = RenderDuct.modelFluid[level - 1];
            for (int s = 0; s < 6; s++) {
                if (RenderDuct.isNonStructureDuct(connection[s])) {
                    sink.render(models[s], 0, 0, 0, sprite, color, true);
                }
            }
            sink.render(models[6], 0, 0, 0, sprite, color, true);
        } else {
            int c = 0;
            for (int s = 0; s < 6; s++) {
                if (RenderDuct.isNonStructureDuct(connection[s])) {
                    c = c | (1 << s);
                }
            }
            sink.render(RenderDuct.modelFluidTubes[c], 0.5, 0.5, 0.5, sprite, color, true);
        }
    }

}
