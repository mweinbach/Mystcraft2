package cofh.redstonearsenal.client.renderer;

import cofh.redstonearsenal.util.FluxShieldingHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;

import static cofh.lib.util.constants.ModIds.ID_REDSTONE_ARSENAL;

/**
 * Port: upstream registered a Forge GUI overlay above the air bubbles and used Forge's running {@code rightHeight}.
 * Fabric's {@code HudRenderCallback} has no such layout, so the row's height is worked out from vanilla's right-hand
 * rows (food or mount health, then air bubbles).
 */
@Environment (EnvType.CLIENT)
public class FluxShieldingOverlay {

    public static final ResourceLocation ICONS = new ResourceLocation(ID_REDSTONE_ARSENAL, "textures/gui/flux_shielding_icons.png");

    public static void render(PoseStack stack, float partialTick) {

        if (FluxShieldingHelper.maximumCharges <= 0) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer() || !(minecraft.getCameraEntity() instanceof Player player)) {
            return;
        }
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();

        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, ICONS);

        int rightHeight = 39;
        // Food, or the mount's health (one row per 20 health).
        if (player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) {
            rightHeight += 10 * Math.max(1, (int) Math.ceil(Math.min(mount.getMaxHealth(), 60.0F) / 20.0F));
        } else {
            rightHeight += 10;
        }
        // Air bubbles.
        if (player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply()) {
            rightHeight += 10;
        }
        int x = width / 2 + 10;
        int y = height - rightHeight;

        for (int i = FluxShieldingHelper.currentCharges; i > 0; --i) {
            GuiComponent.blit(stack, x, y, 0, 0, 9, 9, 27, 27);
            x += 8;
        }
        for (int i = FluxShieldingHelper.maximumCharges - FluxShieldingHelper.currentCharges; i > 0; --i) {
            GuiComponent.blit(stack, x, y, 9, 0, 9, 9, 27, 27);
            x += 8;
        }
        RenderSystem.disableBlend();
    }

}
