package cofh.thermaldynamics.client.gui;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.thermaldynamics.client.gui.element.ElementDirectoryButton;
import cofh.thermaldynamics.client.gui.element.ElementSliderVertical;
import cofh.thermaldynamics.gui.DirectoryEntry;
import cofh.thermaldynamics.gui.container.ContainerTransport;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;

import static cofh.lib.util.helpers.StringHelper.localize;
import static cofh.thermaldynamics.client.gui.element.ElementDirectoryButton.BUTTON_HEIGHT;
import static cofh.thermaldynamics.client.gui.element.ElementDirectoryButton.BUTTON_OFFSET;
import static cofh.thermaldynamics.client.gui.element.ElementDirectoryButton.BUTTON_WIDTH;

/**
 * The Viaduct destination directory (1.12's {@code GuiTransport}): the current end point, a scrolling list of every
 * other end point of the network, and a button to the naming screen.
 */
@Environment (EnvType.CLIENT)
public class GuiTransport extends ContainerScreenCoFH<ContainerTransport> {

    public static final String TEX_PATH = "thermaldynamics:textures/gui/transport.png";
    static final ResourceLocation TEXTURE = new ResourceLocation(TEX_PATH);

    public final static int NUM_ENTRIES = 7;
    final static int SLIDER_WIDTH = 6;

    ElementDirectoryButton[] directoryButtons = new ElementDirectoryButton[0];
    ElementSliderVertical vertical;
    public Button buttonConfig;
    public int x0;
    public int y0;

    public GuiTransport(ContainerTransport container, Inventory inventory, Component title) {

        super(container, inventory, title);
        this.texture = TEXTURE;
        this.imageHeight = 204;
        this.drawInventory = false;
        this.drawTitle = true;
    }

    @Override
    public void init() {

        super.init();

        x0 = (imageWidth - BUTTON_WIDTH) / 2 - SLIDER_WIDTH;
        y0 = font.lineHeight + 28;

        vertical = new ElementSliderVertical(this, imageWidth - 6 - SLIDER_WIDTH, y0, SLIDER_WIDTH, NUM_ENTRIES * BUTTON_HEIGHT + (NUM_ENTRIES - 1) * BUTTON_OFFSET, 10);
        vertical.setVisible(() -> menu.directory != null && menu.directory.size() > NUM_ENTRIES);
        addElement(vertical);

        directoryButtons = new ElementDirectoryButton[NUM_ENTRIES];
        for (int i = 0; i < NUM_ENTRIES; i++) {
            directoryButtons[i] = new ElementDirectoryButton(this, i, x0, y0, TEX_PATH, this::goToDest);
            addElement(directoryButtons[i]);
        }
        // As 1.12, the cursor starts on the first destination.
        double scale = minecraft.getWindow().getGuiScale();
        GLFW.glfwSetCursorPos(minecraft.getWindow().getWindow(), (leftPos + directoryButtons[0].getPosX() + (BUTTON_WIDTH >> 1)) * scale, (topPos + directoryButtons[0].getPosY() + (BUTTON_HEIGHT >> 1)) * scale);

        final String configText = localize("gui.thermaldynamics.transport.config");
        int stringWidth = font.width(configText);
        buttonConfig = addRenderableWidget(new Button(leftPos + imageWidth - 12 - stringWidth, topPos + 16, stringWidth + 8, 16, Component.literal(configText), button -> {
            if (menu.transportDuct != null) {
                menu.transportDuct.sendConfigRequest();
            }
        }));
    }

    @Override
    protected void containerTick() {

        super.containerTick();
        if (menu.transportDuct == null) {
            onClose();
        }
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

        super.renderLabels(poseStack, mouseX, mouseY);

        DirectoryEntry directoryEntry = menu.directoryEntry;

        if (directoryEntry != null) {
            int dy = 15;
            int by = BUTTON_HEIGHT;
            String text = font.plainSubstrByWidth(directoryEntry.getName().getString(), imageWidth - buttonConfig.getWidth() - 16 - by);
            font.draw(poseStack, text, x0 + by + 4, dy + (BUTTON_HEIGHT - 8) / 2F, 0x404040);
        }
        ArrayList<DirectoryEntry> directory = menu.directory;

        if (directory == null) {
            String waiting = localize("gui.thermaldynamics.transport.waiting");
            font.draw(poseStack, waiting, getCenteredOffset(waiting), imageHeight / 2F, 0x404040);
        } else if (directory.isEmpty()) {
            String noDest = localize("gui.thermaldynamics.transport.noDest");
            font.draw(poseStack, noDest, getCenteredOffset(noDest), imageHeight / 2F, 0x404040);
        }
    }

    @Override
    protected void renderBg(PoseStack poseStack, float partialTicks, int mouseX, int mouseY) {

        super.renderBg(poseStack, partialTicks, mouseX, mouseY);

        DirectoryEntry directoryEntry = menu.directoryEntry;
        if (directoryEntry != null && !directoryEntry.icon.isEmpty()) {
            itemRenderer.renderAndDecorateItem(directoryEntry.icon, leftPos + x0 + 3, topPos + 15 + 3);
        }
        for (ElementDirectoryButton button : directoryButtons) {
            DirectoryEntry entry = button.getEntry();
            if (entry != null && !entry.icon.isEmpty()) {
                itemRenderer.renderAndDecorateItem(entry.icon, leftPos + button.getPosX() + 3, topPos + button.getPosY() + 3);
            }
        }
    }

    public void goToDest(DirectoryEntry directoryEntry) {

        if (menu.transportDuct != null) {
            menu.transportDuct.sendRequest(directoryEntry.x, directoryEntry.y, directoryEntry.z);
        }
    }

    /** 1.12's {@code updateElementInformation}: lays the visible page of the directory onto the buttons. */
    protected void updateElementInformation() {

        ArrayList<DirectoryEntry> directory = menu.directory;

        if (directory == null || vertical == null) {
            return;
        }
        boolean needSlider = directory.size() > NUM_ENTRIES;
        int additionalEntries = directory.size() - NUM_ENTRIES;

        vertical.setLimits(0, needSlider ? additionalEntries : 0);

        x0 = (imageWidth - BUTTON_WIDTH) / 2 - (needSlider ? SLIDER_WIDTH : 0);
        int offset = vertical.getValue();

        for (int i = 0; i < directoryButtons.length; i++) {
            int index = offset + i;
            directoryButtons[i].setPosX(x0);
            directoryButtons[i].setEntry(index >= directory.size() ? null : directory.get(index));
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {

        updateElementInformation();
        super.render(poseStack, mouseX, mouseY, partialTick);
    }

    @Override
    protected boolean mouseWheel(double mouseX, double mouseY, double movement) {

        return vertical != null && vertical.visible() && vertical.mouseWheel(mouseX, mouseY, movement);
    }

}
