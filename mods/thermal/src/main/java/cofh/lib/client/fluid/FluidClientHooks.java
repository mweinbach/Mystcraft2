package cofh.lib.client.fluid;

import cofh.lib.fluid.FluidAttributes;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;

/**
 * Fabric replacement for the client fluid hooks Forge runs for every {@code FluidType}: fog color
 * ({@code ForgeHooksClient.getFogColor}), fog distance ({@code ForgeHooksClient.onFogRender}) and the screen overlay
 * drawn while the eyes are in the fluid ({@code IClientFluidTypeExtensions.renderOverlay}). Applied by
 * {@code FogRendererMixin} and {@code ScreenEffectRendererMixin}, for CoFH fluids only.
 */
@Environment (EnvType.CLIENT)
public final class FluidClientHooks {

    private FluidClientHooks() {

    }

    /**
     * The render info of the CoFH fluid the camera is in, below the fluid's surface, or null.
     */
    @Nullable
    private static IFluidRenderInfo cameraFluid(Camera camera, Level level) {

        BlockPos pos = camera.getBlockPosition();
        FluidState state = level.getFluidState(pos);
        if (state.isEmpty() || !FluidAttributes.isCoFH(state.getType())) {
            return null;
        }
        if (camera.getPosition().y >= (double) ((float) pos.getY() + state.getHeight(level, pos))) {
            return null;
        }
        return FluidAttributes.of(state.getType()).getRenderInfo();
    }

    /**
     * End of {@code FogRenderer#setupColor}, before the clear color is set: returns the fog color, as Forge's
     * {@code getFogColor} does.
     */
    public static Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, float red, float green, float blue) {

        Vector3f color = new Vector3f(red, green, blue);
        IFluidRenderInfo info = cameraFluid(camera, level);
        if (info != null) {
            Vector3f modified = info.modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount, color);
            if (modified != null) {
                color = modified;
            }
        }
        return color;
    }

    /**
     * End of {@code FogRenderer#setupFog}, as Forge's {@code onFogRender}: the fluid may change the shader fog.
     */
    public static void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick) {

        Entity entity = camera.getEntity();
        if (entity == null || entity.level == null) {
            return;
        }
        IFluidRenderInfo info = cameraFluid(camera, entity.level);
        if (info != null) {
            float near = RenderSystem.getShaderFogStart();
            float far = RenderSystem.getShaderFogEnd();
            FogShape shape = RenderSystem.getShaderFogShape();
            info.modifyFogRender(camera, mode, renderDistance, partialTick, near, far, shape);
        }
    }

    /**
     * {@code ScreenEffectRenderer#renderScreenEffect}, where vanilla draws the water overlay: draws the overlay of
     * the CoFH fluid the player's eyes are in.
     */
    public static void renderFluidOverlay(Minecraft mc, PoseStack poseStack) {

        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        FluidState state = eyeFluid(player);
        if (state == null) {
            return;
        }
        ResourceLocation texture = FluidAttributes.of(state.getType()).getRenderInfo().getRenderOverlayTexture(mc);
        if (texture != null) {
            renderFluid(mc, poseStack, texture);
        }
    }

    /**
     * The CoFH fluid at the player's eyes, using vanilla's {@code Entity#updateFluidOnEyes} rules, or null.
     */
    @Nullable
    private static FluidState eyeFluid(LocalPlayer player) {

        double eyeY = player.getEyeY() - (double) 0.11111111F;
        if (player.getVehicle() instanceof Boat boat && !boat.isUnderWater() && boat.getBoundingBox().maxY >= eyeY && boat.getBoundingBox().minY <= eyeY) {
            return null;
        }
        BlockPos pos = new BlockPos(player.getX(), eyeY, player.getZ());
        FluidState state = player.level.getFluidState(pos);
        if (state.isEmpty() || !FluidAttributes.isCoFH(state.getType())) {
            return null;
        }
        return pos.getY() + state.getHeight(player.level, pos) > eyeY ? state : null;
    }

    /**
     * Vanilla's {@code ScreenEffectRenderer#renderWater} with the texture as a parameter (Forge's
     * {@code ScreenEffectRenderer.renderFluid}).
     */
    public static void renderFluid(Minecraft mc, PoseStack poseStack, ResourceLocation texture) {

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableTexture();
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        BlockPos pos = new BlockPos(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        float brightness = LightTexture.getBrightness(mc.player.level.dimensionType(), mc.player.level.getMaxLocalRawBrightness(pos));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(brightness, brightness, brightness, 0.1F);
        float uOffset = -mc.player.getYRot() / 64.0F;
        float vOffset = mc.player.getXRot() / 64.0F;
        Matrix4f matrix = poseStack.last().pose();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -1.0F, -1.0F, -0.5F).uv(4.0F + uOffset, 4.0F + vOffset).endVertex();
        buffer.vertex(matrix, 1.0F, -1.0F, -0.5F).uv(0.0F + uOffset, 4.0F + vOffset).endVertex();
        buffer.vertex(matrix, 1.0F, 1.0F, -0.5F).uv(0.0F + uOffset, 0.0F + vOffset).endVertex();
        buffer.vertex(matrix, -1.0F, 1.0F, -0.5F).uv(4.0F + uOffset, 0.0F + vOffset).endVertex();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

}
