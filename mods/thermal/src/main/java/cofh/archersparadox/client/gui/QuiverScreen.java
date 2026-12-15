package cofh.archersparadox.client.gui;

import cofh.archersparadox.inventory.container.QuiverContainer;
import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.util.helpers.RenderHelper;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import static cofh.core.util.helpers.GuiHelper.createSlot;
import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.Constants.PATH_ELEMENTS;
import static cofh.lib.util.Constants.PATH_GUI;

/**
 * Port (finished by the port): upstream's commented-out {@code QuiverScreen} (Thermal's Satchel screen); the port
 * frames the slot the quiver shoots from.
 */
public class QuiverScreen extends ContainerScreenCoFH<QuiverContainer> {

    public static final ResourceLocation TEXTURE = new ResourceLocation(PATH_GUI + "generic.png");
    public static final ResourceLocation TEXTURE_EXT = new ResourceLocation(PATH_GUI + "generic_extension.png");
    public static final ResourceLocation SLOT_OVERLAY = new ResourceLocation(PATH_ELEMENTS + "locked_overlay_slot.png");

    /** Archer's Paradox orange, the quiver's leather. */
    protected static final int SELECTED_COLOR = 0xFFE07B3A;

    protected int renderExtension;

    public QuiverScreen(QuiverContainer container, Inventory inv, Component titleIn) {

        super(container, inv, titleIn);

        texture = TEXTURE;
        info = generatePanelInfo("info.archers_paradox.quiver");

        renderExtension = container.getExtraRows() * 18;
        imageHeight += renderExtension;
    }

    @Override
    public void init() {

        super.init();

        for (int i = 0; i < menu.getContainerInventorySize(); ++i) {
            Slot slot = menu.slots.get(i);
            addElement(createSlot(this, slot.x, slot.y));
        }
    }

    @Override
    protected void renderBg(PoseStack poseStack, float partialTicks, int mouseX, int mouseY) {

        RenderHelper.resetShaderColor();
        RenderHelper.setPosTexShader();
        RenderHelper.setShaderTexture0(texture);

        drawTexturedModalRect(poseStack, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (renderExtension > 0) {
            RenderHelper.setShaderTexture0(TEXTURE_EXT);
            drawTexturedModalRect(poseStack, leftPos, topPos + renderExtension, 0, 0, imageWidth, imageHeight);
        }
        poseStack.pushPose();
        poseStack.translate(leftPos, topPos, 0.0F);

        drawPanels(poseStack, false);
        drawElements(poseStack, false);

        poseStack.popPose();
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

        super.renderLabels(poseStack, mouseX, mouseY);

        int selected = menu.getSelectedSlot();
        if (selected >= 0 && selected < menu.getContainerInventorySize()) {
            Slot slot = menu.slots.get(selected);
            int x = slot.x - 2;
            int y = slot.y - 2;
            fill(poseStack, x, y, x + 20, y + 1, SELECTED_COLOR);
            fill(poseStack, x, y + 19, x + 20, y + 20, SELECTED_COLOR);
            fill(poseStack, x, y, x + 1, y + 20, SELECTED_COLOR);
            fill(poseStack, x + 19, y, x + 20, y + 20, SELECTED_COLOR);
        }

        GlStateManager._enableBlend();
        RenderHelper.setPosTexShader();
        RenderHelper.setShaderTexture0(SLOT_OVERLAY);
        drawTexturedModalRect(poseStack, menu.lockedSlot.x, menu.lockedSlot.y, 0, 0, 16, 16, 16, 16);
        GlStateManager._disableBlend();
    }

}
