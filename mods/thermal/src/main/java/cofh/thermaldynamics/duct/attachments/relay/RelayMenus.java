package cofh.thermaldynamics.duct.attachments.relay;

import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/**
 * Opens the relay's menu; set by {@code cofh.thermaldynamics.init.TDContainers} once the menu type is registered.
 */
public final class RelayMenus {

    @Nullable
    public static Opener opener;

    private RelayMenus() {

    }

    public interface Opener {

        void open(ServerPlayer player, Relay relay);

    }

}
