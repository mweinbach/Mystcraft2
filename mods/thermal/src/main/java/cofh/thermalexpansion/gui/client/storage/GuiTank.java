package cofh.thermalexpansion.gui.client.storage;

import cofh.core.network.packet.server.TileConfigPacket;
import cofh.core.util.helpers.GuiHelper;
import cofh.lib.fluid.FluidStack;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import cofh.thermalexpansion.block.storage.TileTank;
import cofh.thermalexpansion.gui.client.ElementSheetButton;
import cofh.thermalexpansion.gui.container.storage.ContainerTank;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.12's {@code GuiTank}: the 1.12 background ({@code textures/gui/storage/tank.png}) with the medium
 * fluid gauge at (80, 19), the Output button at (35, 41) and the Lock button at (125, 41) drawn from the background's
 * sprite sheet (column 176 = on, 192 = off). cofh.core's security, redstone control and information panels replace
 * 1.12's tabs.
 */
@Environment (EnvType.CLIENT)
public class GuiTank extends AugmentableTileScreen<ContainerTank> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion:textures/gui/storage/tank.png");

    protected final TileTank tank;

    public GuiTank(ContainerTank container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn);
        tank = container.tile;
        texture = TEXTURE;
        info = GuiHelper.generatePanelInfo("tab.thermalexpansion.storage.tank");
        name = "tank";
    }

    @Override
    public void init() {

        super.init();

        addElement(GuiHelper.createMediumFluidStorage(this, 79, 18, tank.getTank()));
        addElement(new ElementSheetButton(this, 35, 41, 16, 16, TEXTURE, () -> tank.getTransferOut() ? 176 : 192, 0, 16, 32, () -> {
            boolean out = !tank.getTransferOut();
            playClickSound(out ? 0.8F : 0.4F);
            boolean prevLock = tank.isLocked();
            sendConfig(out, prevLock);
        }).setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable(tank.getTransferOut() ? "gui.cofh.transferOutEnabled" : "gui.cofh.transferOutDisabled"))));
        addElement(new ElementSheetButton(this, 125, 41, 16, 16, TEXTURE, () -> tank.isLocked() ? 176 : 192, 48, 64, 80, () -> {
            boolean lock = !tank.isLocked();
            playClickSound(lock ? 0.8F : 0.4F);
            sendConfig(tank.getTransferOut(), lock);
        }).setTooltipFactory((element, mouseX, mouseY) -> {
            if (tank.isLocked()) {
                FluidStack fluid = tank.getTankFluid();
                return List.of(Component.translatable("info.cofh.locked").append(fluid.isEmpty() ? Component.empty() : Component.literal(": ").append(StringHelper.getFluidName(fluid))));
            }
            return List.of(Component.translatable("info.cofh.unlocked"));
        }).setEnabled(() -> !tank.getTankFluid().isEmpty() || tank.isLocked()));
    }

    /** 1.12 {@code sendModePacket}: the client sets the value, sends it and restores its own copy. */
    protected void sendConfig(boolean output, boolean lock) {

        boolean prevOut = tank.getTransferOut();
        boolean prevLock = tank.isLocked();
        tank.setClientConfig(output, lock);
        TileConfigPacket.sendToServer(tank);
        tank.setClientConfig(prevOut, prevLock);
    }

}
