package cofh.thermalexpansion.gui.client.dynamo;

import cofh.core.client.gui.element.ElementEnergyStorage;
import cofh.core.inventory.container.ContainerCoFH;
import cofh.thermal.core.client.gui.ThermalGuiHelper;
import cofh.thermal.lib.block.entity.DynamoBlockEntity;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.core.util.helpers.GuiHelper.appendLine;
import static cofh.core.util.helpers.GuiHelper.generatePanelInfo;
import static cofh.lib.util.Constants.PATH_ELEMENTS;
import static cofh.lib.util.helpers.StringHelper.DF0;

/**
 * Thermal Expansion 1.12's {@code GuiDynamoBase}: the 1.12 background ({@code textures/gui/dynamo/<type>.png}) with the
 * energy gauge at (80, 18) and the fuel duration at (115, 35); tabs are cofh.core panels (energy output, augments,
 * redstone control, security, info) as on modern dynamos.
 */
@Environment (EnvType.CLIENT)
public class GuiDynamoLegacy<T extends ContainerCoFH> extends AugmentableTileScreen<T> {

    protected final DynamoBlockEntity dynamo;
    protected final String durationTexture;

    public GuiDynamoLegacy(T container, Inventory inv, DynamoBlockEntity tile, Component titleIn, String type, String durationTexture) {

        super(container, inv, tile, titleIn);
        this.dynamo = tile;
        this.durationTexture = durationTexture;
        texture = new ResourceLocation("thermalexpansion", "textures/gui/dynamo/" + type + ".png");
        info = appendLine(generatePanelInfo("tab.thermalexpansion.dynamo." + type), "info.thermal.dynamo.throttle");
    }

    @Override
    public void init() {

        super.init();

        addPanel(ThermalGuiHelper.createDefaultEnergyProducerPanel(this, dynamo));
        addElement(new ElementEnergyStorage(this, 80, 18, dynamo.getEnergyStorage()) {

            @Override
            public void addTooltip(List<Component> tooltipList, int mouseX, int mouseY) {

                tooltipList.add(Component.translatable("info.cofh.output")
                        .append(Component.literal(": " + DF0.format(100 * (double) dynamo.getCurSpeed() / Math.max(1, dynamo.getMaxSpeed())) + "%")));
            }
        }
                .setSize(16, 42)
                .setTexture(PATH_ELEMENTS + "storage_energy.png", 32, 64));
        addElement(ThermalGuiHelper.createDefaultDuration(this, 115, 35, durationTexture, dynamo));
    }

}
