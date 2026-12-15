package cofh.thermalexpansion.gui.client.storage;

import cofh.core.client.gui.element.ElementBase;
import cofh.core.client.gui.element.ElementButton;
import cofh.core.client.gui.element.ElementTexture;
import cofh.core.network.packet.server.TileConfigPacket;
import cofh.core.util.helpers.GuiHelper;
import cofh.thermal.lib.client.gui.StorageCellScreen;
import cofh.thermalexpansion.block.storage.TileCell;
import cofh.thermalexpansion.gui.container.storage.ContainerCell;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.*;
import static cofh.lib.util.constants.ModIds.ID_COFH_CORE;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;
import static cofh.lib.util.helpers.StringHelper.format;

/**
 * Thermal Expansion 1.12's {@code GuiCell}: the 1.12 background ({@code textures/gui/storage/cell.png}) with the energy
 * gauge at (80, 18), input/output icons at (33, 16) and (123, 16), the receive/send amounts centred on x = 43 and 133,
 * and the -/+ buttons at y = 56. Tabs are cofh.core's panels (redstone control, side configuration, security, info),
 * which replace 1.12's TabRedstoneControl, TabConfiguration, TabSecurity and TabInfo.
 */
@Environment (EnvType.CLIENT)
public class GuiCell extends StorageCellScreen<ContainerCell> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion:textures/gui/storage/cell.png");
    public static final String TEX_INCREMENT = ID_COFH_CORE + ":textures/gui/elements/button_increment.png";
    public static final String TEX_DECREMENT = ID_COFH_CORE + ":textures/gui/elements/button_decrement.png";

    protected final TileCell cell;

    public GuiCell(ContainerCell container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn);
        cell = container.tile;
        texture = TEXTURE;
        info = generatePanelInfo("tab.thermalexpansion.storage.cell");
        name = "energy_cell";
    }

    @Override
    public void init() {

        super.init();

        addElement(new ElementTexture(this, 33, 16).setSize(20, 20).setTexture(INFO_INPUT, 20, 20));
        addElement(new ElementTexture(this, 123, 16).setSize(20, 20).setTexture(INFO_OUTPUT, 20, 20));
        addElement(createDefaultEnergyStorage(this, 80, 18, cell.getEnergyStorage()));

        addElement(button(28, 56, true, false));
        addElement(button(44, 56, true, true));
        addElement(button(118, 56, false, false));
        addElement(button(134, 56, false, true));
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String recv = format(cell.amountInput) + " RF/t";
        String send = format(cell.amountOutput) + " RF/t";
        fontRenderer().draw(matrixStack, recv, getCenteredOffset(recv, 43), 42, 0x404040);
        fontRenderer().draw(matrixStack, send, getCenteredOffset(send, 133), 42, 0x404040);

        super.renderLabels(matrixStack, mouseX, mouseY);
    }

    /** One of 1.12's DecRecv/IncRecv/DecSend/IncSend buttons (shift x20/x100, ctrl x0.1; right click a tenth). */
    protected ElementBase button(int x, int y, boolean input, boolean increase) {

        return new ElementButton(this, x, y) {

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                int change = getChangeAmount(mouseButton);
                float pitch = getPitch(mouseButton) + (increase ? 0.1F : -0.1F);
                playClickSound(pitch);
                int prevIn = cell.amountInput;
                int prevOut = cell.amountOutput;
                if (input) {
                    cell.amountInput += increase ? change : -change;
                } else {
                    cell.amountOutput += increase ? change : -change;
                }
                TileConfigPacket.sendToServer(cell);
                cell.amountInput = prevIn;
                cell.amountOutput = prevOut;
                return true;
            }
        }
                .setTooltipFactory(increase ? GuiHelper::createIncControlTooltip : GuiHelper::createDecControlTooltip)
                .setSize(14, 14)
                .setTexture(increase ? TEX_INCREMENT : TEX_DECREMENT, 42, 14)
                .setEnabled(() -> input
                        ? (increase ? cell.amountInput < cell.getMaxInput() : cell.amountInput > 0)
                        : (increase ? cell.amountOutput < cell.getMaxOutput() : cell.amountOutput > 0));
    }

}
