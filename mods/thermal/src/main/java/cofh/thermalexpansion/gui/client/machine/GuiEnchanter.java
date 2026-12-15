package cofh.thermalexpansion.gui.client.machine;

import cofh.core.client.gui.element.ElementBase;
import cofh.core.client.gui.element.ElementButton;
import cofh.core.network.packet.server.TileConfigPacket;
import cofh.core.util.helpers.RenderHelper;
import cofh.thermal.core.client.gui.ThermalGuiHelper;
import cofh.thermal.lib.client.gui.MachineScreen;
import cofh.thermalexpansion.block.machine.TileEnchanter;
import cofh.thermalexpansion.gui.container.machine.ContainerEnchanter;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.core.util.helpers.GuiHelper.*;

/**
 * Thermal Expansion 1.12's {@code GuiEnchanter}: the 1.12 background ({@code textures/gui/machine/enchanter.png}) with
 * energy at (8, 8), the experience tank at (152, 9), the fluid progress arrow at (79, 34), the book scale at (44, 44)
 * and the Arcana Slot lock button at (80, 53) (drawn from the same texture, as in 1.12).
 */
@Environment (EnvType.CLIENT)
public class GuiEnchanter extends MachineScreen<ContainerEnchanter> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion", "textures/gui/machine/enchanter.png");

    protected final TileEnchanter enchanter;

    public GuiEnchanter(ContainerEnchanter container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn);
        enchanter = container.tile;
        texture = TEXTURE;
        info = generatePanelInfo("tab.thermalexpansion.machine.enchanter");
        name = "enchanter";
    }

    @Override
    public void init() {

        super.init();

        addElement(setClearable(createLargeInputFluidStorage(this, 152, 9, tile.getTank(0), tile), tile, 0));
        addElement(ThermalGuiHelper.createDefaultFluidProgress(this, 79, 34, PROG_ARROW_FLUID_RIGHT, tile));
        addElement(ThermalGuiHelper.createDefaultProgress(this, 79, 34, PROG_ARROW_RIGHT, tile));
        addElement(ThermalGuiHelper.createDefaultSpeed(this, 44, 44, SCALE_BOOK, tile));

        // The Arcana Slot overlay (176, 48) while the slot is locked.
        addElement(new ElementBase(this, 32, 26, 16, 16) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderHelper.setShaderTexture0(TEXTURE);
                gui.drawTexturedModalRect(poseStack, posX(), posY(), 176, 48, 16, 16, 256, 256);
            }
        }.setVisible(() -> enchanter.lockPrimary));

        addElement(new ElementButton(this, 80, 53, 16, 16) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderHelper.setShaderTexture0(TEXTURE);
                int u = enchanter.lockPrimary ? 176 : 192;
                int v = intersectsWith(mouseX, mouseY) ? 16 : 0;
                gui.drawTexturedModalRect(poseStack, posX(), posY(), u, v, 16, 16, 256, 256);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                cofh.lib.util.helpers.SoundHelper.playClickSound(enchanter.lockPrimary ? 0.6F : 0.8F);
                boolean prev = enchanter.lockPrimary;
                enchanter.lockPrimary = !prev;
                TileConfigPacket.sendToServer(enchanter);
                enchanter.lockPrimary = prev;
                return true;
            }
        }.setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable(enchanter.lockPrimary
                ? "gui.thermalexpansion.machine.enchanter.modeLocked" : "gui.thermalexpansion.machine.enchanter.modeUnlocked"))));
    }

}
