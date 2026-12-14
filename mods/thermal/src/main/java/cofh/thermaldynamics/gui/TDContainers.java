package cofh.thermaldynamics.gui;

import cofh.lib.util.helpers.MenuHelper;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.gui.container.ContainerDuctConnection;
import cofh.thermaldynamics.gui.container.ContainerRelay;
import cofh.thermaldynamics.gui.container.ContainerTransport;
import cofh.thermaldynamics.gui.container.ContainerTransportConfig;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;

/**
 * Menu types of the attachment GUIs (1.12's {@code GuiHandler}), and the {@link TDMenus} openers that use them. Each
 * menu sends the duct position and attachment side so the client can find the attachment.
 */
public final class TDContainers {

    public static final ResourceLocation ID_DUCT_CONNECTION = new ResourceLocation(ThermalDynamics.MOD_ID, "duct_connection");
    public static final ResourceLocation ID_RELAY = new ResourceLocation(ThermalDynamics.MOD_ID, "relay");
    public static final ResourceLocation ID_TRANSPORT = new ResourceLocation(ThermalDynamics.MOD_ID, "transport");
    public static final ResourceLocation ID_TRANSPORT_CONFIG = new ResourceLocation(ThermalDynamics.MOD_ID, "transport_config");

    public static MenuType<ContainerDuctConnection> DUCT_CONNECTION;
    public static MenuType<ContainerRelay> RELAY;
    public static MenuType<ContainerTransport> TRANSPORT;
    public static MenuType<ContainerTransportConfig> TRANSPORT_CONFIG;

    private TDContainers() {

    }

    public static void register() {

        if (DUCT_CONNECTION != null) {
            return;
        }
        DUCT_CONNECTION = Registry.register(Registry.MENU, ID_DUCT_CONNECTION, MenuHelper.create(ContainerDuctConnection::fromNetwork));
        RELAY = Registry.register(Registry.MENU, ID_RELAY, MenuHelper.create(ContainerRelay::fromNetwork));
        TRANSPORT = Registry.register(Registry.MENU, ID_TRANSPORT, MenuHelper.create(ContainerTransport::fromNetwork));
        TRANSPORT_CONFIG = Registry.register(Registry.MENU, ID_TRANSPORT_CONFIG, MenuHelper.create(ContainerTransportConfig::fromNetwork));

        TDMenus.connection = (player, attachment) -> MenuHelper.openScreen(player,
                new SimpleMenuProvider((windowId, inventory, menuPlayer) -> new ContainerDuctConnection(windowId, inventory, attachment), Component.translatable(attachment.getName())),
                buffer -> ContainerDuctConnection.writeOpeningData(buffer, attachment));

        TDMenus.relay = (player, attachment) -> MenuHelper.openScreen(player,
                new SimpleMenuProvider((windowId, inventory, menuPlayer) -> new ContainerRelay(windowId, inventory, attachment), Component.translatable(attachment.getName())),
                buffer -> ContainerRelay.writeOpeningData(buffer, attachment));

        TDMenus.transport = (player, duct) -> MenuHelper.openScreen(player,
                new SimpleMenuProvider((windowId, inventory, menuPlayer) -> new ContainerTransport(windowId, inventory, duct), Component.translatable("gui.thermaldynamics.transport.name")),
                buffer -> ContainerTransport.writeDuct(buffer, duct));

        TDMenus.transportConfig = (player, duct) -> MenuHelper.openScreen(player,
                new SimpleMenuProvider((windowId, inventory, menuPlayer) -> new ContainerTransportConfig(windowId, inventory, duct), Component.translatable("gui.thermaldynamics.transport.config")),
                buffer -> ContainerTransport.writeDuct(buffer, duct));
    }

}
