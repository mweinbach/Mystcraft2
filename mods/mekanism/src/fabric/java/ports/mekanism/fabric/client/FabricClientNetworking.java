/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client;

import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import ports.mekanism.fabric.FabricGameEvents;
import mekanism.common.config.MekanismConfigTracker;

/**
 * The server configs a dedicated server sends during login. Mekanism's packet channels, menus and entity spawn data are
 * {@code mekanism.client.network.ClientNetworking}.
 */
final class FabricClientNetworking {

    private FabricClientNetworking() {
    }

    static void install() {
        // The server sends its configs during login. Applying them is queued on the client thread ahead of every play
        // packet, which the client also handles on that thread, so they are in place before the world loads.
        ClientLoginNetworking.registerGlobalReceiver(FabricGameEvents.CONFIG_SYNC, (client, handler, buf, listenerAdder) -> {
            String fileName = buf.readUtf();
            byte[] contents = buf.readByteArray();
            client.execute(() -> MekanismConfigTracker.INSTANCE.receiveSyncedConfig(fileName, contents));
            return CompletableFuture.completedFuture(PacketByteBufs.empty());
        });
        // A login that fails after the configs arrived never reaches a world. Leaving a world clears them in
        // MinecraftMixin, once the level and player are gone.
        ClientLoginConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(MekanismConfigTracker.INSTANCE::clearSyncedConfigs));
    }
}
