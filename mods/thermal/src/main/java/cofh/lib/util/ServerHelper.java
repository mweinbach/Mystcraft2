package cofh.lib.util;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;

/**
 * Tracks the running server, integrated or dedicated.
 */
public final class ServerHelper {

    private static MinecraftServer server;
    private static boolean registered;

    private ServerHelper() {

    }

    public static synchronized void register() {

        if (registered) {
            return;
        }
        registered = true;
        ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            if (server == s) {
                server = null;
            }
        });
    }

    @Nullable
    public static MinecraftServer getCurrentServer() {

        return server;
    }

}
