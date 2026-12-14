package cofh.thermaldynamics.client.gui;

import cofh.thermaldynamics.gui.TDContainers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Registers the attachment screens for the menu types of {@link TDContainers}.
 */
@Environment (EnvType.CLIENT)
public final class TDScreens {

    private TDScreens() {

    }

    public static void register() {

        MenuScreens.register(TDContainers.DUCT_CONNECTION, GuiDuctConnection::new);
        MenuScreens.register(TDContainers.RELAY, GuiRelay::new);
        MenuScreens.register(TDContainers.TRANSPORT, GuiTransport::new);
        MenuScreens.register(TDContainers.TRANSPORT_CONFIG, GuiTransportConfig::new);
    }

}
