package cofh.thermaldynamics.render;

import cofh.thermaldynamics.duct.tiles.TileGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Windowed Omniducts (1.10.2 - 1.12's {@code RenderDuctOmni}): travelling items, then the fluid inside.
 */
@Environment (EnvType.CLIENT)
public class RenderDuctOmni extends RenderDuctItems {

    private final RenderDuctFluids fluids;

    public RenderDuctOmni(BlockEntityRendererProvider.Context context) {

        super(context);
        fluids = new RenderDuctFluids(context);
    }

    @Override
    public void render(TileGrid tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        super.render(tile, partialTicks, poseStack, buffers, light, overlay);
        fluids.render(tile, partialTicks, poseStack, buffers, light, overlay);
    }

}
