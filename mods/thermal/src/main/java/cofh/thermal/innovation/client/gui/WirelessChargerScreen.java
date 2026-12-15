package cofh.thermal.innovation.client.gui;

import cofh.core.client.gui.element.ElementScaled;
import cofh.core.util.helpers.GuiHelper;
import cofh.thermal.core.client.gui.ThermalGuiHelper;
import cofh.thermal.innovation.inventory.container.WirelessChargerContainer;
import cofh.thermal.lib.client.gui.AugmentableTileScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import static cofh.core.util.helpers.GuiHelper.*;
import static cofh.lib.util.constants.ModIds.ID_THERMAL;
import static cofh.lib.util.helpers.StringHelper.format;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Port (finished by the port): the Wireless Charger's screen, laid out like the Soil Infuser's (whose background it
 * uses): energy, charge slot, a flux gauge for the share of its transfer rate in use, its area and the players it
 * charged last tick.
 */
public class WirelessChargerScreen extends AugmentableTileScreen<WirelessChargerContainer> {

    public static final ResourceLocation TEXTURE = new ResourceLocation(ID_THERMAL + ":textures/gui/container/soil_infuser.png");

    public WirelessChargerScreen(WirelessChargerContainer container, Inventory inv, Component titleIn) {

        super(container, inv, container.tile, titleIn);
        texture = TEXTURE;
        info = generatePanelInfo("info.thermal.wireless_charger");
    }

    @Override
    public void init() {

        super.init();

        if (tile.getEnergyStorage() != null && tile.getEnergyStorage().getMaxEnergyStored() > 0) {
            addPanel(ThermalGuiHelper.createDefaultEnergyUserPanel(this, tile));
            addElement(GuiHelper.setClearable(createDefaultEnergyStorage(this, 8, 8, tile.getEnergyStorage()), tile, 0));
        }
        addElement(new ElementScaled(this, 44, 34)
                .setQuantity(() -> menu.tile.getMaxSpeed() <= 0 ? 0 : Math.min(16, (int) Math.ceil(16.0 * menu.tile.getLastTransfer() / menu.tile.getMaxSpeed())))
                .setSize(16, 16)
                .setTexture(SCALE_FLUX, 32, 16));
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String size = format(1 + 2L * menu.tile.getRadius());
        fontRenderer().draw(matrixStack, localize("info.cofh.area") + ": " + size + " x " + size + " x " + size, 70, 32, 0x404040);
        fontRenderer().draw(matrixStack, localize("info.thermal.wireless_charger.players") + ": " + menu.tile.getLastPlayers(), 70, 44, 0x404040);

        super.renderLabels(matrixStack, mouseX, mouseY);
    }

}
