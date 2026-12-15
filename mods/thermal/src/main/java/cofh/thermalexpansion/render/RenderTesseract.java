package cofh.thermalexpansion.render;

import cofh.thermalexpansion.block.ender.TileTesseract;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Thermal Expansion 4 (1.7.10)'s {@code RenderTesseractStarfield}: a tuned Tesseract's core is a moving starfield.
 * 1.7.10 drew it with CoFH's starfield shader (or, without shaders, with the end portal's texture-generated layers);
 * the port draws the core cube (0.15 - 0.85) with vanilla's end portal render type, the same starfield, as the Thermal
 * Dynamics port does for Warp ducts.
 */
@Environment (EnvType.CLIENT)
public class RenderTesseract implements BlockEntityRenderer<TileTesseract> {

    static final float MIN = 0.15F;
    static final float MAX = 0.85F;

    public RenderTesseract(BlockEntityRendererProvider.Context context) {

    }

    @Override
    public void render(TileTesseract tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {

        if (!tile.isActive) {
            return;
        }
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffers.getBuffer(RenderType.endPortal());
        // Vanilla TheEndPortalRenderer's faces (counter-clockwise from outside), on the core cube; 0 = MIN, 1 = MAX.
        face(matrix, consumer, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1); // south
        face(matrix, consumer, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0, 0); // north
        face(matrix, consumer, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0); // east
        face(matrix, consumer, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0); // west
        face(matrix, consumer, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1); // down
        face(matrix, consumer, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0); // up
    }

    private static float v(int corner) {

        return corner == 0 ? MIN : MAX;
    }

    private static void face(Matrix4f m, VertexConsumer c, int x0, int y0, int z0, int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3) {

        c.vertex(m, v(x0), v(y0), v(z0)).endVertex();
        c.vertex(m, v(x1), v(y1), v(z1)).endVertex();
        c.vertex(m, v(x2), v(y2), v(z2)).endVertex();
        c.vertex(m, v(x3), v(y3), v(z3)).endVertex();
    }

}
