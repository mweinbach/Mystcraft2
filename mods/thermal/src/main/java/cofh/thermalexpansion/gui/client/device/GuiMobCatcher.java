package cofh.thermalexpansion.gui.client.device;

import cofh.core.network.packet.server.TileConfigPacket;
import cofh.thermalexpansion.block.device.TileMobCatcher;
import cofh.thermalexpansion.gui.container.device.ContainerMobCatcher;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.core.util.helpers.GuiHelper.createInputSlot;
import static cofh.core.util.helpers.GuiHelper.createOutputSlot;
import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * 1.12 {@code GuiMobCatcher}: the Morb input, four outputs and the capture mode button (all, hostile, passive; left
 * click cycles forward, right click back).
 */
@Environment (EnvType.CLIENT)
public class GuiMobCatcher extends GuiDeviceBase<ContainerMobCatcher> {

    public static final String[] TOOLTIPS = {
            "gui.thermalexpansion.device.mob_catcher.modeAll",
            "gui.thermalexpansion.device.mob_catcher.modeHostile",
            "gui.thermalexpansion.device.mob_catcher.modeFriendly"};

    protected final TileMobCatcher catcher;

    public GuiMobCatcher(ContainerMobCatcher container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn, TileMobCatcher.TYPE);
        catcher = container.tile;
    }

    @Override
    public void init() {

        super.init();
        addElement(createInputSlot(this, 35, 35, device));
        addElement(createOutputSlot(this, 107, 26, device));
        addElement(createOutputSlot(this, 125, 26, device));
        addElement(createOutputSlot(this, 107, 44, device));
        addElement(createOutputSlot(this, 125, 44, device));

        ElementSheetButton mode = new ElementSheetButton(this, 80, 53, 16, 16, () -> 176 + Math.floorMod(catcher.mode, 3) * 16, 0, 16, 32, mouseButton -> {
            playClickSound(0.6F + catcher.mode * 0.1F);
            byte prev = catcher.mode;
            catcher.mode = (byte) Math.floorMod(prev + (mouseButton == 1 ? -1 : 1), 3);
            TileConfigPacket.sendToServer(catcher);
            catcher.mode = prev;
        });
        mode.setTexture(texture, 256, 256);
        mode.setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable(TOOLTIPS[Math.floorMod(catcher.mode, 3)])));
        addElement(mode);
    }

}
