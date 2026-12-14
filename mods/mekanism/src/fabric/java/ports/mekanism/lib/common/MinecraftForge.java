/*
 * Mekanism 1.19.2 port - Fabric implementation of the Forge API shapes Mekanism uses.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.lib.common;

import ports.mekanism.lib.eventbus.api.EventBus;
import ports.mekanism.lib.eventbus.api.IEventBus;

public final class MinecraftForge {

    /**
     * The game event bus. Only client events and capability attachment still go through it; Mekanism's common and server game
     * listeners are on Fabric API callbacks and {@code MekanismCommonEvents}.
     */
    public static final IEventBus EVENT_BUS = new EventBus("forge");

    private MinecraftForge() {
    }
}
