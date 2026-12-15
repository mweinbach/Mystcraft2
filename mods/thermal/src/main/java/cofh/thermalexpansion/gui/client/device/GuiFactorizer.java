package cofh.thermalexpansion.gui.client.device;

import cofh.core.network.packet.server.TileConfigPacket;
import cofh.thermalexpansion.block.device.TileFactorizer;
import cofh.thermalexpansion.gui.container.device.ContainerFactorizer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.core.util.helpers.GuiHelper.createInputSlot;
import static cofh.core.util.helpers.GuiHelper.createLargeOutputSlot;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * 1.12 {@code GuiFactorizer}: input and output slots (blue/orange when a side takes input/gives output) and the mode
 * button at (80, 53) from the 1.12 texture's sheet (Combine or Split).
 */
@Environment (EnvType.CLIENT)
public class GuiFactorizer extends GuiDeviceBase<ContainerFactorizer> {

    protected final TileFactorizer factorizer;

    public GuiFactorizer(ContainerFactorizer container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, TileFactorizer.TYPE);
        factorizer = container.tile;
    }

    @Override
    public void init() {

        super.init();
        addElement(createInputSlot(this, 44, 26, device));
        addElement(createLargeOutputSlot(this, 116, 26, device));

        ElementSheetButton mode = new ElementSheetButton(this, 80, 53, 16, 16, () -> factorizer.recipeMode ? 176 : 192, 0, 16, 32, mouseButton -> {
            playClickSound(factorizer.recipeMode ? 0.6F : 0.8F);
            boolean prev = factorizer.recipeMode;
            factorizer.recipeMode = !prev;
            TileConfigPacket.sendToServer(factorizer);
            factorizer.recipeMode = prev;
        });
        mode.setTexture(texture, 256, 256);
        mode.setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable("gui.thermalexpansion.device.factorizer." + (factorizer.recipeMode ? "modeSplit" : "modeCombine"))));
        addElement(mode);
    }

}
