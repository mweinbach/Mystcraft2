package cofh.thermalexpansion.gui.client.device;

import cofh.core.client.gui.element.ElementBase;
import cofh.core.client.gui.element.ElementConditionalLayered;
import cofh.core.client.gui.element.panel.ConfigPanel;
import cofh.lib.util.helpers.BlockHelper;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import cofh.thermalexpansion.block.device.TileActivator;
import cofh.thermalexpansion.block.device.TileDevice1710Base;
import cofh.thermalexpansion.gui.container.device.ContainerDevice1710;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import static cofh.core.util.helpers.GuiHelper.createDefaultEnergyStorage;
import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.api.control.IReconfigurable.SideConfig.*;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.7.10's {@code GuiActivator} and {@code GuiBreaker} on their 1.7.10 backgrounds
 * ({@code textures/gui/te1710/activator.png}, {@code breaker.png}). The Activator has its energy gauge at (8, 8) and
 * the four setting buttons from its sheet: click (120, 20), sneak (144, 20), slot order (120, 44) and aim (144, 44).
 * Tabs are cofh.core's panels (redstone control, side configuration with the 1.7.10 device and config textures,
 * security, augments for the Terrain Smasher, info), which replace 1.7.10's TabRedstone, TabConfiguration,
 * TabSecurity and TabInfo.
 */
@Environment (EnvType.CLIENT)
public class GuiDevice1710 extends AugmentableTileScreen<ContainerDevice1710> {

    private static final String TEX = "thermalexpansion:block/te1710/";

    protected final TileDevice1710Base device;
    protected final String id;

    public GuiDevice1710(ContainerDevice1710 container, Inventory inv, Component title) {

        super(container, inv, container.tile, title);
        device = container.tile;
        id = device instanceof TileActivator ? "activator" : "breaker";
        texture = new ResourceLocation("thermalexpansion", "textures/gui/te1710/" + id + ".png");
        info = generatePanelInfo("tab.thermalexpansion.device." + id);
        name = "device_" + id;
    }

    @Override
    public void init() {

        super.init();
        addPanel(new ConfigPanel(this, device, device::getFacing).addConditionals(sideConfigs()));
        if (device instanceof TileActivator activator) {
            addElement(createDefaultEnergyStorage(this, 8, 8, activator.getEnergyStorage()));
            addElement(button(120, 20, 0, () -> activator.leftClick ? 176 : 196, 0, () -> activator.leftClick ? 0.8F : 0.6F,
                    () -> activator.leftClick ? "info.thermalexpansion.clickLeft" : "info.thermalexpansion.clickRight"));
            addElement(button(144, 20, 1, () -> activator.actsSneaking ? 176 : 196, 60, () -> activator.actsSneaking ? 0.6F : 0.8F,
                    () -> activator.actsSneaking ? "info.thermalexpansion.sneakOn" : "info.thermalexpansion.sneakOff"));
            addElement(button(120, 44, 2, () -> 176 + activator.tickSlot * 20, 120, () -> 0.6F + activator.tickSlot * 0.1F,
                    () -> activator.tickSlot == 0 ? "info.thermalexpansion.slotsRR" : activator.tickSlot == 1 ? "info.thermalexpansion.slotsRand" : "info.thermalexpansion.slotsFirst"));
            addElement(button(144, 44, 3, () -> 176 + activator.angle * 20, 180, () -> 0.6F + activator.angle * 0.1F,
                    () -> activator.angle == 0 ? "info.thermalexpansion.angleLow" : activator.angle == 1 ? "info.thermalexpansion.angleLevel" : "info.thermalexpansion.angleHigh"));
        }
    }

    /** A 1.7.10 sheet button (20x20; the hover row 20 pixels below) that sends one setting change. */
    protected ElementBase button(int x, int y, int action, IntSupplier u, int v, Supplier<Float> pitch, Supplier<String> tooltip) {

        return new ElementBase(this, x, y, 20, 20) {

            @Override
            public void drawBackground(PoseStack poseStack, int mouseX, int mouseY) {

                RenderSystem.setShaderTexture(0, GuiDevice1710.this.texture);
                drawTexturedModalRect(poseStack, posX(), posY(), u.getAsInt(), v + (intersectsWith(mouseX, mouseY) ? 20 : 0), 20, 20);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                menu.sendAction(action);
                playClickSound(pitch.get());
                return true;
            }
        }.setTooltipFactory((e, mx, my) -> List.of(Component.translatable(tooltip.get())));
    }

    /** The six faces in ConfigPanel order (top, left, face, right, bottom, back) relative to the device's facing. */
    protected ElementConditionalLayered[] sideConfigs() {

        List<Function<Direction, Direction>> order = List.of(BlockHelper::above, BlockHelper::left, f -> f, BlockHelper::right, BlockHelper::below, BlockHelper::opposite);
        ElementConditionalLayered[] out = new ElementConditionalLayered[6];
        for (int k = 0; k < 6; ++k) {
            Function<Direction, Direction> rel = order.get(k);
            Supplier<Direction> side = () -> rel.apply(device.getFacing());
            ElementConditionalLayered element = new ElementConditionalLayered(this);
            if (k == 2) {
                element.addSprite(TEX + "device/device_face_" + id, () -> !device.isActive);
                element.addSprite(TEX + "device/device_active_" + id, () -> device.isActive);
            } else {
                element.addSprite(TEX + "device/device_side", () -> true);
                element.addSprite(TEX + "config/config_blue", () -> device.reconfigControl().getSideConfig(side.get()) == SIDE_INPUT);
                element.addSprite(TEX + "config/config_orange", () -> device.reconfigControl().getSideConfig(side.get()) == SIDE_OUTPUT);
                element.addSprite(TEX + "config/config_open", () -> device.reconfigControl().getSideConfig(side.get()) == SIDE_BOTH);
            }
            out[k] = (ElementConditionalLayered) element.setSize(16, 16);
        }
        return out;
    }

}
