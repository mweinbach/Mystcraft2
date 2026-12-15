package cofh.thermalexpansion.gui.client.storage;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.panel.SecurityPanel;
import cofh.core.util.helpers.GuiHelper;
import cofh.core.util.helpers.RenderHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.block.storage.TileStrongbox;
import cofh.thermalexpansion.gui.container.storage.ContainerStrongbox;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Thermal Expansion 1.12's {@code GuiStrongbox}: CoFH Core's storage background for the box's size
 * ({@code cofh_core:textures/gui/storage/storage_<slots>.png}, 14 + 18 x row size wide and 112 + 18 x rows high), the
 * security panel while the box is secured, and the information panel (with the Holding hint while it has none).
 */
@Environment (EnvType.CLIENT)
public class GuiStrongbox extends ContainerScreenCoFH<ContainerStrongbox> {

    protected final TileStrongbox tile;
    protected final int texSize;

    public GuiStrongbox(ContainerStrongbox container, Inventory inv, Component titleIn) {

        super(container, inv, titleIn);
        tile = container.tile;
        int index = container.storageIndex;
        int slots = TileStrongbox.STORAGE_SIZE[index];
        texture = new ResourceLocation("cofh_core:textures/gui/storage/storage_" + slots + ".png");
        texSize = slots >= 81 ? 512 : 256;
        imageWidth = 14 + 18 * MathHelper.clamp(index, 9, 14);
        imageHeight = 112 + 18 * MathHelper.clamp(index, 2, 9);
        info = GuiHelper.generatePanelInfo("tab.thermalexpansion.storage.strongbox");
        if (!tile.isCreativeTier() && !tile.hasHolding()) {
            info += "\n\n" + localize("tab.thermalexpansion.storage.enchant");
        }
    }

    @Override
    public void init() {

        super.init();
        if (TileStrongbox.enableSecurity) {
            addPanel(new SecurityPanel(this, tile, SecurityHelper.getID(player)));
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
