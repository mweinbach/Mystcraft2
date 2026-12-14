package cofh.lib.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.util.function.Supplier;

/**
 * Picks client or server implementations without loading the client class on a dedicated server: each argument is a
 * supplier of a constructor reference, so only the chosen side's class is ever resolved.
 */
public final class SidedHelper {

    private SidedHelper() {

    }

    public static boolean isClient() {

        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    public static <T> T forSide(Supplier<Supplier<T>> client, Supplier<Supplier<T>> server) {

        return isClient() ? client.get().get() : server.get().get();
    }

}
