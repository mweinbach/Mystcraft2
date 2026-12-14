/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.client;

import moze_intel.projecte.config.ProjectEConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ports.projecte.fabric.FabricGameEvents;

/**
 * Receives the server configs a dedicated server sends, and forgets them on disconnect.
 */
final class FabricClientNetworking {

    private FabricClientNetworking() {
    }

    static void install() {
        ClientPlayNetworking.registerGlobalReceiver(FabricGameEvents.CONFIG_SYNC, (client, handler, buf, responseSender) -> {
            String fileName = buf.readUtf();
            byte[] contents = buf.readByteArray();
            client.execute(() -> ProjectEConfig.acceptSyncedConfig(fileName, contents));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ProjectEConfig::clearSyncedConfigs));
    }
}
