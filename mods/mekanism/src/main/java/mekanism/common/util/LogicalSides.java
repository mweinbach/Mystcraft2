/*
 * Mekanism 1.19.2 port - native Fabric side checks.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.common.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Which physical side this is and which logical side the current thread is on. Upstream asked Forge's {@code FMLEnvironment},
 * {@code DistExecutor} and {@code EffectiveSide}.
 */
public final class LogicalSides {

    private LogicalSides() {
    }

    /**
     * @return Whether this is the physical client.
     */
    public static boolean isPhysicalClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    /**
     * Guesses the logical side from the current thread, as Forge's {@code EffectiveSide} does: on the physical client only the
     * render thread and the client's network threads are client side.
     *
     * @return Whether the current thread is on the logical client.
     */
    public static boolean isClientThread() {
        if (!isPhysicalClient()) {
            return false;
        }
        String name = Thread.currentThread().getName();
        return name.equals("Render thread") || name.startsWith("Netty Client IO") || name.startsWith("Netty Epoll Client IO");
    }

    /**
     * @return Whether the current thread is on the logical server.
     */
    public static boolean isServerThread() {
        return !isClientThread();
    }
}
