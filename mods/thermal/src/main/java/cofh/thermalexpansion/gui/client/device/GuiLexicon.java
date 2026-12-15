package cofh.thermalexpansion.gui.client.device;

import cofh.thermalexpansion.block.device.TileLexicon;
import cofh.thermalexpansion.gui.container.device.ContainerLexicon;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.createInputSlot;
import static cofh.core.util.helpers.GuiHelper.createLargeOutputSlot;

/**
 * 1.12 {@code GuiLexicon}: input and output slots (blue/orange when a side takes input/gives output) around the
 * transmutation array.
 */
@Environment (EnvType.CLIENT)
public class GuiLexicon extends GuiDeviceBase<ContainerLexicon> {

    public GuiLexicon(ContainerLexicon container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, TileLexicon.TYPE);
    }

    @Override
    public void init() {

        super.init();
        addElement(createInputSlot(this, 26, 35, device));
        addElement(createLargeOutputSlot(this, 134, 35, device));
    }

}
