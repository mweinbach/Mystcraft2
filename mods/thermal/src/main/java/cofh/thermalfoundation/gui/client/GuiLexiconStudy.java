package cofh.thermalfoundation.gui.client;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.util.helpers.GuiHelper;
import cofh.thermalexpansion.gui.client.device.ElementSheetButton;
import cofh.thermalfoundation.gui.container.ContainerLexiconStudy;
import cofh.thermalfoundation.util.LexiconManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Thermal Foundation 1.12's {@code GuiLexiconStudy}: the 1.12 book texture with the searchable list of item groups
 * (1.12 ore names; here tag ids) at (22, 104), eight rows tall with a scroll bar at (184, 105), the group's entry with
 * previous/next arrows, and set/clear preference buttons.
 */
@Environment (EnvType.CLIENT)
public class GuiLexiconStudy extends ContainerScreenCoFH<ContainerLexiconStudy> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalfoundation:textures/gui/lexicon_study.png");
    protected static final int LIST_X = 22;
    protected static final int LIST_Y = 104;
    protected static final int LIST_W = 162;
    protected static final int LIST_H = 82;
    protected static final int ROW_H = 10;
    protected static final int ROWS = 8;

    protected final ContainerLexiconStudy lexicon;
    protected EditBox searchBox;
    protected final List<String> oreNames = new ArrayList<>();
    protected int selected = -1;
    protected int scroll;

    public GuiLexiconStudy(ContainerLexiconStudy container, Inventory inv, Component titleIn) {

        super(container, inv, Component.translatable("gui.thermalfoundation.lexicon.study"));
        lexicon = container;
        texture = TEXTURE;
        drawTitle = false;
        drawInventory = false;
        imageWidth = 206;
        imageHeight = 204;
        info = GuiHelper.generatePanelInfo("tab.thermalfoundation.lexicon.study");
    }

    @Override
    public void init() {

        super.init();
        addElement(button(57, 31, 206, 0, ContainerLexiconStudy.ORE_PREV, true));
        addElement(button(129, 31, 226, 0, ContainerLexiconStudy.ORE_NEXT, true));
        addElement(button(78, 59, 206, 60, ContainerLexiconStudy.SET_PREFERRED, false));
        addElement(button(108, 59, 226, 60, ContainerLexiconStudy.CLEAR_PREFERRED, false));

        searchBox = new EditBox(font, leftPos + 42, topPos + 87, 124, 10, Component.empty());
        searchBox.setBordered(false);
        searchBox.setMaxLength(64);
        searchBox.setTextColor(0xFFFFFF);
        searchBox.setResponder(this::buildOreList);
        addRenderableWidget(searchBox);

        buildOreList("");
    }

    protected ElementSheetButton button(int x, int y, int sheetX, int sheetY, byte command, boolean arrows) {

        ElementSheetButton button = new ElementSheetButton(this, x, y, 20, 20, () -> sheetX, sheetY, sheetY + 20, sheetY + 40, mouseButton -> lexicon.sendCommand(command, ""));
        button.setTexture(texture, 256, 256);
        if (arrows) {
            button.setEnabled(lexicon::hasMultipleOres);
            button.setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable(lexicon.hasMultipleOres() ? (command == ContainerLexiconStudy.ORE_PREV ? "gui.thermalfoundation.lexicon.prevEntry" : "gui.thermalfoundation.lexicon.nextEntry") : "gui.thermalfoundation.lexicon.singleEntry")));
        } else if (command == ContainerLexiconStudy.SET_PREFERRED) {
            button.setEnabled(lexicon::canSetPreferred);
            button.setTooltipFactory((element, mouseX, mouseY) -> element.enabled() ? List.of(Component.translatable("gui.thermalfoundation.lexicon.setPreference")) : Collections.emptyList());
        } else {
            button.setEnabled(lexicon::hasPreferredOre);
            button.setTooltipFactory((element, mouseX, mouseY) -> element.enabled() ? List.of(Component.translatable("gui.thermalfoundation.lexicon.clearPreference")) : Collections.emptyList());
        }
        return button;
    }

    protected void buildOreList(String search) {

        oreNames.clear();
        String query = search.toLowerCase(Locale.ROOT);
        for (TagKey<Item> tag : LexiconManager.getSortedOreNames()) {
            String name = tag.location().toString();
            if (query.isEmpty() || name.toLowerCase(Locale.ROOT).contains(query)) {
                oreNames.add(name);
            }
        }
        scroll = 0;
        select(oreNames.isEmpty() ? -1 : 0);
    }

    protected void select(int index) {

        selected = index;
        if (index >= 0 && index < oreNames.size()) {
            lexicon.onSelectionChanged(oreNames.get(index));
        }
    }

    protected int maxScroll() {

        return Math.max(0, oreNames.size() - ROWS);
    }

    @Override
    protected void renderBg(PoseStack matrixStack, float partialTicks, int mouseX, int mouseY) {

        super.renderBg(matrixStack, partialTicks, mouseX, mouseY);
        int x = leftPos + LIST_X;
        int y = topPos + LIST_Y;
        fill(matrixStack, x, y, x + LIST_W, y + LIST_H, 0x30000000);
        for (int i = 0; i < ROWS && scroll + i < oreNames.size(); ++i) {
            int index = scroll + i;
            int rowY = y + 1 + i * ROW_H;
            if (index == selected) {
                fill(matrixStack, x, rowY, x + LIST_W, rowY + ROW_H, 0xFF000000);
            }
            String name = font.plainSubstrByWidth(oreNames.get(index), LIST_W - 4);
            font.draw(matrixStack, name, x + 2, rowY + 1, index == selected ? 0xFFFFFF : 0x404040);
        }
        // 1.12 SliderVertical at (184, 105), 8 x 80.
        int sx = leftPos + 184;
        int sy = topPos + 105;
        fill(matrixStack, sx, sy, sx + 8, sy + 80, 0x40000000);
        int knob = maxScroll() <= 0 ? 0 : scroll * (80 - 12) / maxScroll();
        fill(matrixStack, sx, sy + knob, sx + 8, sy + knob + 12, 0xFF787878);
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String name = title.getString();
        font.draw(matrixStack, name, getCenteredOffset(name, 103), 16, 0xddbb1d);
        if (!searchBox.isFocused() && searchBox.getValue().isEmpty()) {
            String search = "<" + Component.translatable("gui.thermalfoundation.lexicon.search").getString() + ">";
            font.draw(matrixStack, search, getCenteredOffset(search, 103), 88, 0xe0e0e0);
        }
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

        double x = mouseX - leftPos - LIST_X;
        double y = mouseY - topPos - LIST_Y;
        if (x >= 0 && x < LIST_W && y >= 1 && y < 1 + ROWS * ROW_H) {
            int index = scroll + (int) ((y - 1) / ROW_H);
            if (index < oreNames.size()) {
                select(index);
                return true;
            }
        }
        double sx = mouseX - leftPos - 184;
        double sy = mouseY - topPos - 105;
        if (sx >= 0 && sx < 8 && sy >= 0 && sy < 80 && maxScroll() > 0) {
            scroll = (int) Math.round(sy / 80.0 * maxScroll());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double movement) {

        if (movement != 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(movement)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, movement);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        if (searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {

        if (searchBox.isFocused()) {
            return searchBox.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void containerTick() {

        super.containerTick();
        searchBox.tick();
    }

}
