package cofh.thermaldynamics.gui;

import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/**
 * Opens attachment menus (1.12's {@code GuiHandler} ids). The openers are installed by {@code TDContainers} once the
 * menu types are registered.
 */
public final class TDMenus {

    @Nullable
    public static Opener<ConnectionBase> connection;
    @Nullable
    public static Opener<Relay> relay;
    @Nullable
    public static Opener<DuctUnitTransport> transport;
    @Nullable
    public static Opener<DuctUnitTransport> transportConfig;

    private TDMenus() {

    }

    public static boolean open(ServerPlayer player, ConnectionBase attachment) {

        if (connection == null) {
            return false;
        }
        connection.open(player, attachment);
        return true;
    }

    public static boolean open(ServerPlayer player, Relay attachment) {

        if (relay == null) {
            return false;
        }
        relay.open(player, attachment);
        return true;
    }

    /** The Viaduct destination directory (1.12's {@code GuiHandler.TILE_ID} for a Viaduct). */
    public static boolean open(ServerPlayer player, DuctUnitTransport duct) {

        if (transport == null) {
            return false;
        }
        transport.open(player, duct);
        return true;
    }

    /** The Viaduct naming menu (1.12's {@code GuiHandler.TILE_CONFIG_ID}). */
    public static boolean openConfig(ServerPlayer player, DuctUnitTransport duct) {

        if (transportConfig == null) {
            return false;
        }
        transportConfig.open(player, duct);
        return true;
    }

    public interface Opener<T> {

        void open(ServerPlayer player, T attachment);

    }

}
