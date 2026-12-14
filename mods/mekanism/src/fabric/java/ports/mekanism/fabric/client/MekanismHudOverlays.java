/*
 * Mekanism 1.19.2 port - Fabric client hooks.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Mekanism's HUD overlays. Upstream registered two with Forge: the module HUD above the hotbar and the MekaSuit energy
 * bar above the armor bar. Fabric's {@code HudRenderCallback} only runs after the whole HUD, which would draw the energy
 * bar without knowing how tall the health and armor rows are, so the port's {@code Gui} mixin calls these at those two
 * points instead.
 */
public final class MekanismHudOverlays {

    private static final List<Overlay> ABOVE_HOTBAR = new ArrayList<>();
    private static final List<Overlay> ABOVE_ARMOR = new ArrayList<>();
    private static final HudContext CONTEXT = new HudContext();

    private MekanismHudOverlays() {
    }

    public static void registerAboveHotbar(Overlay overlay) {
        ABOVE_HOTBAR.add(overlay);
    }

    public static void registerAboveArmor(Overlay overlay) {
        ABOVE_ARMOR.add(overlay);
    }

    public static void afterHotbar(PoseStack poseStack, float partialTick) {
        render(ABOVE_HOTBAR, poseStack, partialTick);
    }

    public static void afterPlayerHealth(PoseStack poseStack, float partialTick) {
        CONTEXT.updateHeights();
        render(ABOVE_ARMOR, poseStack, partialTick);
    }

    private static void render(List<Overlay> overlays, PoseStack poseStack, float partialTick) {
        if (overlays.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        for (Overlay overlay : overlays) {
            overlay.render(CONTEXT, poseStack, partialTick, width, height);
        }
    }

    @FunctionalInterface
    public interface Overlay {

        void render(HudContext gui, PoseStack poseStack, float partialTick, int screenWidth, int screenHeight);
    }

    /**
     * What an overlay needs to know about the HUD around it: how high the status bar stacks on each side of the hotbar
     * reach, measured from the bottom of the screen. An overlay that draws a row adds its height.
     */
    public static final class HudContext {

        public int leftHeight = 39;
        public int rightHeight = 39;

        private HudContext() {
        }

        public boolean shouldDrawSurvivalElements() {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer() && minecraft.getCameraEntity() instanceof Player;
        }

        public void setupOverlayRenderState(boolean blend, boolean depthTest) {
            if (blend) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
            } else {
                RenderSystem.disableBlend();
            }
            if (depthTest) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
            RenderSystem.enableTexture();
            RenderSystem.setShaderTexture(0, GuiComponent.GUI_ICONS_LOCATION);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
        }

        /**
         * The heights vanilla's health, armor, food and air rows reach, the way {@code Gui.renderPlayerHealth} lays
         * them out.
         */
        private void updateHeights() {
            leftHeight = 39;
            rightHeight = 39;
            Minecraft minecraft = Minecraft.getInstance();
            if (!shouldDrawSurvivalElements() || !(minecraft.getCameraEntity() instanceof Player player)) {
                return;
            }
            float maxHealth = Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), Mth.ceil(player.getHealth()));
            int absorption = Mth.ceil(player.getAbsorptionAmount());
            int healthRows = Mth.ceil((maxHealth + absorption) / 2.0F / 10.0F);
            int rowHeight = Math.max(10 - (healthRows - 2), 3);
            leftHeight += (healthRows - 1) * rowHeight + 10;
            if (player.getArmorValue() > 0) {
                leftHeight += 10;
            }
            if (!(player.getVehicle() instanceof LivingEntity vehicle) || !vehicle.showVehicleHealth()) {
                rightHeight += 10;
            }
            if (player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply()) {
                rightHeight += 10;
            }
        }
    }
}
