package cofh.thermalexpansion.gui.client.dynamo;

import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoReactant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.SCALE_FLAME_GREEN;
import static cofh.core.util.helpers.GuiHelper.createLargeFluidStorage;
import static cofh.core.util.helpers.GuiHelper.setClearable;

/**
 * Thermal Expansion 1.12's {@code GuiDynamoReactant}: reactant slot, energy, green flame and the fuel tank at (152, 9).
 */
@Environment (EnvType.CLIENT)
public class GuiDynamoReactant extends GuiDynamoLegacy<ContainerDynamoReactant> {

    public GuiDynamoReactant(ContainerDynamoReactant container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, "reactant", SCALE_FLAME_GREEN);
    }

    @Override
    public void init() {

        super.init();

        addElement(setClearable(createLargeFluidStorage(this, 152, 9, dynamo.getTank(0)), dynamo, 0));
    }

}
