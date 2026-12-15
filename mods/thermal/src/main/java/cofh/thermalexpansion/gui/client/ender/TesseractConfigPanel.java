package cofh.thermalexpansion.gui.client.ender;

import cofh.core.client.gui.IGuiAccess;
import cofh.core.client.gui.element.panel.ConfigPanel;
import cofh.core.client.gui.element.panel.PanelBase;
import cofh.core.util.helpers.RenderHelper;
import cofh.thermalexpansion.block.ender.TesseractRegistry.Resource;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.network.TesseractPackets;
import cofh.thermalexpansion.render.TesseractClient;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;

import java.util.List;

import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Thermal Expansion 4 (1.7.10)'s {@code TabConfigTesseract}: one button per resource (items, fluid, energy) cycling
 * send only, receive only, send/receive and blocked (left click forward, right click back), and a summary of what the
 * Tesseract sends and receives.
 */
@Environment (EnvType.CLIENT)
public class TesseractConfigPanel extends PanelBase {

    private static final Resource[] BUTTONS = {Resource.ITEMS, Resource.FLUID, Resource.ENERGY};
    private static final String[] RESOURCE_KEYS = {"info.cofh.items", "info.cofh.fluid", "info.cofh.energy"};

    private final TileTesseract tile;

    public TesseractConfigPanel(IGuiAccess gui, TileTesseract tile) {

        super(gui, ConfigPanel.defaultSide);
        headerColor = ConfigPanel.defaultHeaderColor;
        subheaderColor = ConfigPanel.defaultSubHeaderColor;
        textColor = ConfigPanel.defaultTextColor;
        backgroundColor = ConfigPanel.defaultBackgroundColor;
        maxHeight = 92;
        maxWidth = 100;
        this.tile = tile;
    }

    private String summary(boolean send) {

        StringBuilder text = new StringBuilder();
        int count = 0;
        for (int i = 0; i < BUTTONS.length; i++) {
            if (send ? tile.modeSend(BUTTONS[i]) : tile.modeReceive(BUTTONS[i])) {
                if (count++ > 0) {
                    text.append(", ");
                }
                text.append(localize(RESOURCE_KEYS[i]));
            }
        }
        return count == BUTTONS.length ? localize("info.cofh.all") : count == 0 ? localize("info.cofh.none") : text.toString();
    }

    @Override
    protected void drawForeground(PoseStack matrixStack) {

        drawPanelIcon(matrixStack, TesseractClient.ICON_CONFIG);
        if (!fullyOpen) {
            return;
        }
        fontRenderer().drawShadow(matrixStack, localize("info.cofh.configuration"), sideOffset() + 18, 6, headerColor);
        fontRenderer().drawShadow(matrixStack, localize("info.cofh.sending") + ":", sideOffset() + 6, 42, subheaderColor);
        fontRenderer().drawShadow(matrixStack, localize("info.cofh.receiving") + ":", sideOffset() + 6, 66, subheaderColor);
        for (int i = 0; i < BUTTONS.length; i++) {
            gui.drawIcon(matrixStack, TesseractClient.ICON_MODES[tile.getMode(BUTTONS[i])], 24 + 18 * i, 20);
        }
        fontRenderer().draw(matrixStack, summary(true), sideOffset() + 14, 54, textColor);
        fontRenderer().draw(matrixStack, summary(false), sideOffset() + 14, 78, textColor);
        RenderHelper.resetShaderColor();
    }

    @Override
    protected void drawBackground(PoseStack poseStack) {

        super.drawBackground(poseStack);
        if (!fullyOpen) {
            return;
        }
        float colorR = (backgroundColor >> 16 & 255) / 255.0F * 0.6F;
        float colorG = (backgroundColor >> 8 & 255) / 255.0F * 0.6F;
        float colorB = (backgroundColor & 255) / 255.0F * 0.6F;
        RenderHelper.setPosTexShader();
        RenderSystem.setShaderColor(colorR, colorG, colorB, 1.0F);
        gui.drawTexturedModalRect(poseStack, 18, 16, 16, 20, 64, 24);
        RenderHelper.resetShaderColor();
    }

    @Override
    public void addTooltip(List<Component> tooltipList, int mouseX, int mouseY) {

        if (!fullyOpen) {
            tooltipList.add(Component.translatable("info.cofh.configuration"));
            return;
        }
        int x = mouseX - posX();
        int y = mouseY - posY();
        for (int i = 0; i < BUTTONS.length; i++) {
            if (24 + 18 * i <= x && x < 40 + 18 * i && 20 <= y && y < 36) {
                tooltipList.add(Component.translatable(RESOURCE_KEYS[i]).append(": ").append(Component.translatable(cofh.thermalexpansion.block.ender.ItemBlockTesseract.MODES[tile.getMode(BUTTONS[i])])));
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        if (!fullyOpen) {
            return false;
        }
        double x = mouseX - posX();
        double y = mouseY - posY();
        if (x < 18 || x > 82 || y < 16 || y > 40) {
            return false;
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            if (24 + 18 * i <= x && x < 40 + 18 * i && 20 <= y && y < 36 && (mouseButton == 0 || mouseButton == 1)) {
                byte[] modes = {tile.modeItem, tile.modeFluid, tile.modeEnergy};
                modes[i] = (byte) Math.floorMod(modes[i] + (mouseButton == 0 ? 1 : -1), 4);
                playClickSound(mouseButton == 0 ? 0.8F : 0.6F);
                TesseractPackets.sendSettings(tile, tile.getFrequency(), modes[0], modes[1], modes[2]);
            }
        }
        return true;
    }

}
