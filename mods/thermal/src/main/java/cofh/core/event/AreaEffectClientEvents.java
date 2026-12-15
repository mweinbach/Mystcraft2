package cofh.core.event;

import cofh.core.util.helpers.AreaEffectHelper;
import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static cofh.core.util.helpers.AreaEffectHelper.validAreaEffectItem;
import static cofh.core.util.helpers.AreaEffectHelper.validAreaEffectMiningItem;

/**
 * Outlines and break progress for the extra blocks an area tool will affect.
 * <p>
 * Port: Forge's {@code RenderHighlightEvent.Block} became Fabric's {@link WorldRenderEvents#BLOCK_OUTLINE}; the
 * vanilla outline of the targeted block still draws.
 */
@Environment (EnvType.CLIENT)
public class AreaEffectClientEvents {

    private AreaEffectClientEvents() {

    }

    private static boolean drawingArea;

    public static void register() {

        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            renderBlockHighlights(context, outline.blockPos());
            return true;
        });
    }

    private static void renderBlockHighlights(WorldRenderContext context, BlockPos target) {

        LocalPlayer player = Minecraft.getInstance().player;
        if (drawingArea || player == null || context.matrixStack() == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!validAreaEffectItem(stack)) {
            return;
        }
        Camera camera = context.camera();
        ImmutableList<BlockPos> areaBlocks = AreaEffectHelper.getAreaBlocks(stack, target, player);
        if (areaBlocks.isEmpty()) {
            return;
        }
        LevelRenderer levelRenderer = context.worldRenderer();
        PoseStack matrix = context.matrixStack();
        VertexConsumer vertexBuilder = levelRenderer.renderBuffers.bufferSource().getBuffer(RenderType.lines());
        Entity viewEntity = camera.getEntity();
        Level world = player.level;

        Vec3 vec3d = camera.getPosition();
        double d0 = vec3d.x();
        double d1 = vec3d.y();
        double d2 = vec3d.z();

        matrix.pushPose();
        // Port: Fabric fires BLOCK_OUTLINE from renderHitOutline itself, so drawing the area's outlines with it would
        // re-enter this handler for every area block (and recurse until the stack overflows).
        drawingArea = true;
        try {
            for (BlockPos pos : areaBlocks) {
                if (world.getWorldBorder().isWithinBounds(pos)) {
                    levelRenderer.renderHitOutline(matrix, vertexBuilder, viewEntity, d0, d1, d2, pos, world.getBlockState(pos));
                }
            }
        } finally {
            drawingArea = false;
        }
        matrix.popPose();

        MultiPlayerGameMode gamemode = Minecraft.getInstance().gameMode;
        if (gamemode == null || !gamemode.isDestroying()) {
            return;
        }
        if (!validAreaEffectMiningItem(stack)) {
            return;
        }
        drawBlockDamageTexture(gamemode, levelRenderer, matrix, camera, world, areaBlocks);
    }

    // region HELPERS
    private static void drawBlockDamageTexture(MultiPlayerGameMode gameMode, LevelRenderer levelRenderer, PoseStack posestack, Camera camera, Level level, List<BlockPos> areaBlocks) {

        double d0 = camera.getPosition().x;
        double d1 = camera.getPosition().y;
        double d2 = camera.getPosition().z;

        int progress = (int) (gameMode.destroyProgress * 10.0F) - 1;
        if (progress < 0 || progress > 10) {
            return;
        }
        progress = Math.min(progress + 1, 9); // Ensure that for whatever reason the progress level doesn't go OOB.

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        VertexConsumer vertexBuilder = levelRenderer.renderBuffers.crumblingBufferSource().getBuffer(ModelBakery.DESTROY_TYPES.get(progress));

        for (BlockPos pos : areaBlocks) {
            posestack.pushPose();
            posestack.translate((double) pos.getX() - d0, (double) pos.getY() - d1, (double) pos.getZ() - d2);
            PoseStack.Pose matrixEntry = posestack.last();
            VertexConsumer matrixBuilder = new SheetedDecalTextureGenerator(vertexBuilder, matrixEntry.pose(), matrixEntry.normal());
            dispatcher.renderBreakingTexture(level.getBlockState(pos), pos, level, posestack, matrixBuilder);
            posestack.popPose();
        }
    }
    // endregion
}
