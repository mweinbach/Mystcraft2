package cofh.thermalexpansion.gui.client.ender;

import cofh.core.util.helpers.RenderHelper;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import cofh.thermalexpansion.block.ender.TesseractFrequencies;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.gui.container.ender.ContainerTesseract;
import cofh.thermalexpansion.network.TesseractPackets;
import cofh.thermalexpansion.network.TesseractPackets.ClientChannel;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Thermal Expansion 4 (1.7.10)'s {@code GuiTesseract} on its 1.7.10 background ({@code textures/gui/ender/tesseract.png},
 * no player inventory): the frequency field (0-999) with Set Frequency and Disable buttons, the name field with Add and
 * Remove Frequency buttons, and the list of the channel's named frequencies (the tuned one on Resonant Ender, a click
 * copies an entry into the fields) with its scroll bar. The panels are cofh.core's redstone control and security
 * panels, the Tesseract configuration panel (1.7.10 {@code TabConfigTesseract}) and the information panel, which
 * also carries 1.7.10's tutorial tab text.
 */
@Environment (EnvType.CLIENT)
public class GuiTesseract extends AugmentableTileScreen<ContainerTesseract> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion:textures/gui/ender/tesseract.png");
    static final ResourceLocation ENDER = new ResourceLocation("thermal:block/fluids/ender_still");

    static final int LIST_X = 7;
    static final int LIST_Y = 58;
    static final int LIST_W = 130;
    static final int LIST_H = 104;
    static final int ROW_H = 10;
    static final int ROWS = LIST_H / ROW_H;
    static final int SLIDER_X = 140;
    static final int SLIDER_Y = 58;
    static final int SLIDER_W = 14;
    static final int SLIDER_H = 102;

    /** x, y, size, u, v (normal; hovered at v + size, disabled at v + 2 * size) of 1.7.10's four buttons. */
    static final int[][] BUTTONS = {{131, 18, 20, 208, 192}, {151, 18, 20, 228, 192}, {139, 40, 16, 208, 128}, {155, 40, 16, 224, 128}};
    static final String[] BUTTON_TIPS = {"info.cofh.setFrequency", "info.cofh.disable", "info.cofh.addFrequency", "info.cofh.removeFrequency"};

    protected final TileTesseract tesseract;
    protected EditBox freqField;
    protected EditBox nameField;
    protected List<Map.Entry<Integer, String>> entries = new ArrayList<>();
    protected int version = -1;
    protected int scroll;
    protected int selected = -1;
    protected boolean dragging;

    public GuiTesseract(ContainerTesseract container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn);
        tesseract = container.tile;
        texture = TEXTURE;
        drawInventory = false;
        // 1.7.10's info tab, followed by its tutorial tab (redstone, configuration and security tutorials).
        info = generatePanelInfo("tab.thermalexpansion.ender.tesseract") + "\n\n" + localize("info.cofh.tutorial.tabRedstone")
                + "\n\n" + localize("info.cofh.tutorial.tabConfiguration.2") + "\n\n" + localize("info.cofh.tutorial.tabSecurity");
        name = "tesseract";
        imageHeight = 166;
    }

    @Override
    public void init() {

        String freqText = freqField == null ? (tesseract.getFrequency() >= 0 ? String.valueOf(tesseract.getFrequency()) : "") : freqField.getValue();
        String nameText = nameField == null ? "" : nameField.getValue();
        super.init();
        addPanel(new TesseractConfigPanel(this, tesseract));

        freqField = new EditBox(font, leftPos + 104, topPos + 29, 24, 9, Component.translatable("info.cofh.frequency"));
        freqField.setBordered(false);
        freqField.setMaxLength(3);
        freqField.setFilter(s -> s.chars().allMatch(Character::isDigit));
        freqField.setTextColor(0xFFFFFF);
        freqField.setValue(freqText);
        nameField = new EditBox(font, leftPos + 10, topPos + 45, 124, 9, Component.translatable("info.thermalexpansion.tesseract.name"));
        nameField.setBordered(false);
        nameField.setMaxLength(TesseractFrequencies.MAX_NAME_LENGTH);
        nameField.setTextColor(0xFFFFFF);
        nameField.setValue(nameText);
        addRenderableWidget(freqField);
        addRenderableWidget(nameField);
        version = -1;
    }

    protected String channel() {

        return tesseract.channel();
    }

    protected int typedFrequency() {

        try {
            return freqField.getValue().isEmpty() ? -1 : Integer.parseInt(freqField.getValue());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    protected boolean buttonEnabled(int button) {

        int freq = typedFrequency();
        String existing = freq < 0 ? null : ClientChannel.name(channel(), freq);
        String typedName = nameField.getValue();
        return switch (button) {
            case 0 -> freq >= 0 && freq != tesseract.getFrequency();
            case 1 -> tesseract.getFrequency() != -1;
            case 2 -> freq >= 0 && !typedName.isBlank() && !typedName.equals(existing);
            default -> freq >= 0 && !typedName.isBlank() && typedName.equals(existing);
        };
    }

    protected void press(int button) {

        int freq = typedFrequency();
        switch (button) {
            case 0 -> TesseractPackets.sendSettings(tesseract, freq, tesseract.modeItem, tesseract.modeFluid, tesseract.modeEnergy);
            case 1 -> TesseractPackets.sendSettings(tesseract, -1, tesseract.modeItem, tesseract.modeFluid, tesseract.modeEnergy);
            case 2 -> TesseractPackets.sendName(tesseract, freq, nameField.getValue());
            default -> TesseractPackets.sendRemove(tesseract, freq);
        }
        playClickSound(0.7F);
    }

    @Override
    protected void containerTick() {

        super.containerTick();
        freqField.tick();
        nameField.tick();
        if (version != ClientChannel.version()) {
            boolean first = version == -1;
            version = ClientChannel.version();
            entries = ClientChannel.entries(channel());
            scroll = Math.max(0, Math.min(scroll, entries.size() - ROWS));
            if (first && nameField.getValue().isEmpty() && tesseract.getFrequency() >= 0) {
                String current = ClientChannel.name(channel(), tesseract.getFrequency());
                if (current != null) {
                    nameField.setValue(current);
                }
            }
        }
    }

    protected int maxScroll() {

        return Math.max(0, entries.size() - ROWS);
    }

    @Override
    protected void renderBg(PoseStack matrixStack, float partialTicks, int mouseX, int mouseY) {

        super.renderBg(matrixStack, partialTicks, mouseX, mouseY);
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;

        RenderHelper.setPosTexShader();
        RenderHelper.setShaderTexture0(TEXTURE);
        for (int i = 0; i < BUTTONS.length; i++) {
            int[] b = BUTTONS[i];
            boolean enabled = buttonEnabled(i);
            boolean hover = enabled && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[2];
            drawTexturedModalRect(matrixStack, leftPos + b[0], topPos + b[1], b[3], b[4] + (enabled ? (hover ? b[2] : 0) : 2 * b[2]), b[2], b[2]);
        }
        // List rows: the tuned frequency on Resonant Ender (1.7.10 ListBoxElementEnderText), the selected one highlighted.
        TextureAtlasSprite ender = minecraft.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(ENDER);
        for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
            Map.Entry<Integer, String> entry = entries.get(scroll + row);
            int y = topPos + LIST_Y + row * ROW_H;
            if (entry.getKey() == tesseract.getFrequency()) {
                RenderHelper.setBlockTextureSheet();
                for (int x = 0; x < LIST_W; x += 16) {
                    blit(matrixStack, leftPos + LIST_X + x, y, getBlitOffset(), Math.min(16, LIST_W - x), ROW_H, ender);
                }
            } else if (entry.getKey() == selected) {
                fill(matrixStack, leftPos + LIST_X, y, leftPos + LIST_X + LIST_W, y + ROW_H, 0xFF3C3C3C);
            }
        }
        // Scroll bar knob.
        int max = maxScroll();
        if (max > 0) {
            int knobH = Math.max(8, SLIDER_H * ROWS / entries.size());
            int knobY = SLIDER_Y + (SLIDER_H - knobH) * scroll / max;
            fill(matrixStack, leftPos + SLIDER_X + 1, topPos + knobY + 1, leftPos + SLIDER_X + SLIDER_W - 1, topPos + knobY + knobH - 1, 0xFF8B8B8B);
            fill(matrixStack, leftPos + SLIDER_X + 1, topPos + knobY + 1, leftPos + SLIDER_X + SLIDER_W - 2, topPos + knobY + 2, 0xFFFFFFFF);
        }
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        super.renderLabels(matrixStack, mouseX, mouseY);
        for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
            Map.Entry<Integer, String> entry = entries.get(scroll + row);
            int color = entry.getKey() == tesseract.getFrequency() || entry.getKey() == selected ? 0xFFFFA0 : 0xE0E0E0;
            String text = entry.getKey() + ": " + entry.getValue();
            font.draw(matrixStack, font.plainSubstrByWidth(text, LIST_W - 4), LIST_X + 2, LIST_Y + row * ROW_H + 1, color);
        }
    }

    @Override
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float partialTick) {

        super.render(matrixStack, mouseX, mouseY, partialTick);
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        for (int i = 0; i < BUTTONS.length; i++) {
            int[] b = BUTTONS[i];
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[2]) {
                renderTooltip(matrixStack, List.of(Component.translatable(BUTTON_TIPS[i])), Optional.empty(), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        double mx = mouseX - leftPos;
        double my = mouseY - topPos;
        if (mouseButton == 0) {
            for (int i = 0; i < BUTTONS.length; i++) {
                int[] b = BUTTONS[i];
                if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[2]) {
                    if (buttonEnabled(i)) {
                        press(i);
                    }
                    return true;
                }
            }
            if (mx >= LIST_X && mx < LIST_X + LIST_W && my >= LIST_Y && my < LIST_Y + ROWS * ROW_H) {
                int index = scroll + (int) (my - LIST_Y) / ROW_H;
                if (index < entries.size()) {
                    Map.Entry<Integer, String> entry = entries.get(index);
                    selected = entry.getKey();
                    freqField.setValue(String.valueOf(entry.getKey()));
                    nameField.setValue(entry.getValue());
                    playClickSound(1.0F);
                }
                return true;
            }
            if (mx >= SLIDER_X && mx < SLIDER_X + SLIDER_W && my >= SLIDER_Y && my < SLIDER_Y + SLIDER_H) {
                dragging = true;
                dragScroll(my);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    protected void dragScroll(double my) {

        int max = maxScroll();
        if (max > 0) {
            scroll = (int) Math.round(Math.max(0, Math.min(1, (my - SLIDER_Y) / SLIDER_H)) * max);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {

        if (dragging) {
            dragScroll(mouseY - topPos);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {

        dragging = false;
        return super.mouseReleased(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double movement) {

        double mx = mouseX - leftPos;
        double my = mouseY - topPos;
        if (mx >= LIST_X && mx < SLIDER_X + SLIDER_W && my >= LIST_Y && my < LIST_Y + LIST_H) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(movement)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, movement);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        // Typing in a field must not close the screen with the inventory key (1.7.10 text fields kept the keyboard).
        if (keyCode != InputConstants.KEY_ESCAPE && (freqField.isFocused() || nameField.isFocused())) {
            EditBox field = freqField.isFocused() ? freqField : nameField;
            if (keyCode == InputConstants.KEY_RETURN && field == freqField && buttonEnabled(0)) {
                press(0);
                return true;
            }
            field.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

}
