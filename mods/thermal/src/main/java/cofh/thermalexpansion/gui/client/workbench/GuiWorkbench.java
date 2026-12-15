package cofh.thermalexpansion.gui.client.workbench;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.client.gui.element.panel.SecurityPanel;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.block.workbench.BlockWorkbench;
import cofh.thermalexpansion.block.workbench.TileWorkbench;
import cofh.thermalexpansion.gui.container.workbench.ContainerWorkbench;
import cofh.thermalexpansion.item.ItemSchematic;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.7.10's {@code GuiWorkbench} on its 1.7.10 backgrounds ({@code workbench_1}-{@code 4}): the
 * selected schematic is framed (red when the slot is empty), grid slots the inventory cannot fill are tinted, and
 * two buttons beside the grid load the selected schematic into the grid (or clear the grid) and write the grid's
 * recipe to the selected schematic.
 */
@Environment (EnvType.CLIENT)
public class GuiWorkbench extends ContainerScreenCoFH<ContainerWorkbench> {

    protected final TileWorkbench workbench;

    public GuiWorkbench(ContainerWorkbench container, Inventory inv, Component title) {

        super(container, inv, title);
        workbench = container.tile;
        int gui = workbench.getWorkbenchType().gui;
        texture = new ResourceLocation("thermalexpansion", "textures/gui/te1710/workbench_" + gui + ".png");
        imageWidth = gui == 3 ? 212 : gui == 4 ? 230 : 176;
        imageHeight = gui == 1 ? 210 : 228;
        info = generatePanelInfo("tab.thermalexpansion.workbench");
        if (workbench.getWorkbenchType() == BlockWorkbench.Type.CREATIVE) {
            info += "\n\n" + Component.translatable("tab.thermalexpansion.workbench.creative").getString();
        }
    }

    boolean gridNotEmpty() {

        return workbench.getCraftingGrid().stream().anyMatch(s -> !s.isEmpty());
    }

    @Override
    public void init() {

        super.init();
        addPanel(new SecurityPanel(this, workbench, SecurityHelper.getID(player)));
        int gx = menu.gridX;
        // Get (load the schematic) / clear the grid.
        addElement(new ElementBase(this, gx + 54, 19, 16, 16) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderSystem.setShaderTexture(0, GuiWorkbench.this.texture);
                int v = gridNotEmpty() ? 96 : 48;
                int row = !enabled() ? 2 : intersectsWith(mouseX, mouseY) ? 1 : 0;
                drawTexturedModalRect(poseStack, posX(), posY(), 240, v + row * 16, 16, 16);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                if (gridNotEmpty()) {
                    menu.sendAction(ContainerWorkbench.ACTION_CLEAR);
                    playClickSound(0.6F);
                } else {
                    menu.sendAction(ContainerWorkbench.ACTION_GRID);
                    playClickSound(0.8F);
                }
                return true;
            }
        }.setEnabled(() -> gridNotEmpty() || ItemSchematic.isWritten(workbench.getSelectedSchematic()))
                .setTooltipFactory((e, mx, my) -> List.of(Component.translatable(gridNotEmpty() ? "info.thermalexpansion.gridClear" : "info.thermalexpansion.gridSet"))));
        // Write the grid to the schematic.
        addElement(new ElementBase(this, gx + 54, 55, 16, 16) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderSystem.setShaderTexture(0, GuiWorkbench.this.texture);
                int row = !enabled() ? 2 : intersectsWith(mouseX, mouseY) ? 1 : 0;
                drawTexturedModalRect(poseStack, posX(), posY(), 240, row * 16, 16, 16);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                menu.sendAction(ContainerWorkbench.ACTION_WRITE);
                playClickSound(0.8F);
                return true;
            }
        }.setEnabled(() -> !workbench.getSelectedSchematic().isEmpty() && !menu.result.getItem(0).isEmpty())
                .setTooltipFactory((e, mx, my) -> List.of(Component.translatable(workbench.getSelectedSchematic().isEmpty() ? "info.thermalexpansion.noSchematic"
                        : menu.result.getItem(0).isEmpty() ? "info.thermalexpansion.noRecipe" : "info.thermalexpansion.writeSchematic"))));
    }

    @Override
    public void containerTick() {

        super.containerTick();
        if (!workbench.canPlayerChange(player)) {
            onClose();
        }
        menu.updateMissing();
    }

    @Override
    protected void renderBg(PoseStack poseStack, float partialTicks, int mouseX, int mouseY) {

        super.renderBg(poseStack, partialTicks, mouseX, mouseY);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        // 1.7.10 drawCurSelection.
        int sel = workbench.selectedSchematic;
        int x = leftPos + menu.schematicX - 2 + (sel % menu.schematicsPerRow) * 19;
        int y = topPos + 16 + (sel / menu.schematicsPerRow) * 19;
        blit(poseStack, x, y, 236, workbench.getSelectedSchematic().isEmpty() ? 196 : 176, 20, 20);
        // 1.7.10 drawCurMissing.
        int offset = workbench.getWorkbenchType() == BlockWorkbench.Type.CREATIVE ? 160 : 144;
        RenderSystem.enableBlend();
        for (int i = 0; i < 9; i++) {
            if (menu.missing[i]) {
                blit(poseStack, leftPos + menu.gridX + (i % 3) * 18, topPos + 19 + (i / 3) * 18, 240, offset, 16, 16);
            }
        }
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {

        fontRenderer().draw(poseStack, title, 8, 6, 0x404040);
        drawPanels(poseStack, true);
        drawElements(poseStack, true);
    }

}
