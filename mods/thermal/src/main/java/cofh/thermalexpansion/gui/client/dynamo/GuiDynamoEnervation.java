package cofh.thermalexpansion.gui.client.dynamo;

import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoEnervation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.SCALE_FLUX;

/**
 * Thermal Expansion 1.12's {@code GuiDynamoEnervation}: fuel slot, energy and the flux scale.
 */
@Environment (EnvType.CLIENT)
public class GuiDynamoEnervation extends GuiDynamoLegacy<ContainerDynamoEnervation> {

    public GuiDynamoEnervation(ContainerDynamoEnervation container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, "enervation", SCALE_FLUX);
    }

}
