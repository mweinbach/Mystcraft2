package cofh.thermalexpansion.gui.client.storage;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.panel.SecurityPanel;
import cofh.core.util.helpers.GuiHelper;
import cofh.core.util.helpers.RenderHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.item.ItemSatchel;
import cofh.thermalexpansion.gui.container.storage.ContainerSatchel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Thermal Expansion 1.12's {@code GuiSatchel}: CoFH Core's storage background for the satchel's size, the information
 * panel of its kind (with the Holding hint while it could take Holding and has none) and the security panel while it
 * is secured.
 */
@Environment (EnvType.CLIENT)
public class GuiSatchel extends ContainerScreenCoFH<ContainerSatchel> {

    protected final int texSize;

    public GuiSatchel(ContainerSatchel container, Inventory inv, Component titleIn) {

        super(container, inv, titleIn);
        int index = container.storageIndex;
        int slots = ItemSatchel.STORAGE_SIZE[index];
        texture = new ResourceLocation("cofh_core:textures/gui/storage/storage_" + slots + ".png");
        texSize = slots >= 81 ? 512 : 256;
        imageWidth = 14 + 18 * MathHelper.clamp(index, 9, 14);
        imageHeight = 112 + 18 * MathHelper.clamp(index, 2, 9);
        info = GuiHelper.generatePanelInfo(container.isCreative ? "tab.thermalexpansion.storage.satchel_c" : container.isVoid ? "tab.thermalexpansion.storage.satchel_v" : "tab.thermalexpansion.storage.satchel");
        if (!container.isCreative && !container.isVoid && !ItemSatchel.hasHoldingEnchant(container.containerStack)) {
            info += "\n\n" + localize("tab.thermalexpansion.storage.enchant");
        }
    }

    @Override
    public void init() {

        super.init();
        if (ItemSatchel.enableSecurity && SecurityHelper.hasSecurity(menu.containerStack)) {
            addPanel(new SecurityPanel(this, menu, SecurityHelper.getID(player)));
        }
    }

    @Override
    protected void renderBg(PoseStack matrixStack, float partialTicks, int mouseX, int mouseY) {

        RenderHelper.setPosTexShader();
        RenderHelper.resetShaderColor();
        RenderHelper.setShaderTexture0(texture);
        drawTexturedModalRect(matrixStack, leftPos, topPos, 0, 0, imageWidth, imageHeight, texSize, texSize);
        matrixStack.pushPose();
        matrixStack.translate(leftPos, topPos, 0.0F);
        drawPanels(matrixStack, false);
        drawElements(matrixStack, false);
        matrixStack.popPose();
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String name = localize(title.getString());
        fontRenderer().draw(matrixStack, name, getCenteredOffset(name), 6, 0x404040);
        fontRenderer().draw(matrixStack, localize("container.inventory"), 8 + 9 * (MathHelper.clamp(menu.storageIndex, 9, 14) - 9), imageHeight - 96 + 3, 0x404040);
        drawPanels(matrixStack, true);
        drawElements(matrixStack, true);
    }

}
