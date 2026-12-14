/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.client;

import moze_intel.projecte.ClientRegistration;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import ports.projecte.fabric.FabricLifecycle;

/**
 * The Fabric client entrypoint: registers ProjectE's client content, then finishes loading once the window exists.
 */
public final class FabricClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricClientNetworking.install();
        // Key presses with modifiers are counted before any tick listener reads them.
        ClientTickEvents.START_CLIENT_TICK.register(client -> ports.projecte.lib.client.settings.ForgeKeyMapping.tickAll());
        ClientRegistration.init();
    }

    /**
     * Client entrypoints run before the window exists, while Forge finished loading once a GL context is current. Called
     * just before the initial resource reload.
     */
    public static void beforeInitialResourceReload() {
        FabricLifecycle.finishClient();
    }
}
