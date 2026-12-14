package cofh.thermaldynamics.gui;

import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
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

    public interface Opener<T> {

        void open(ServerPlayer player, T attachment);

    }

}
