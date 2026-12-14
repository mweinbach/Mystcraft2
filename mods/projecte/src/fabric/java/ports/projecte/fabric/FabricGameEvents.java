/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric;

import java.util.Map;
import moze_intel.projecte.config.PEConfigType;
import moze_intel.projecte.config.ProjectEConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Loads ProjectE's server configs with each server and sends them to clients on other machines. Registered before ProjectE
 * itself, so its listeners see the server's configs.
 */
public final class FabricGameEvents {

    public static final ResourceLocation CONFIG_SYNC = new ResourceLocation("projecte", "fabric_config_sync");

    private FabricGameEvents() {
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(FabricGameEvents::serverStarting);
        ServerLifecycleEvents.SERVER_STOPPED.register(FabricGameEvents::serverStopped);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> syncServerConfigs(server, handler.getPlayer()));
    }

    private static void serverStarting(MinecraftServer server) {
        FabricPlatform.INSTANCE.setServer(server);
        ProjectEConfig.loadConfigs(PEConfigType.SERVER);
    }

    private static void serverStopped(MinecraftServer server) {
        ProjectEConfig.unloadConfigs(PEConfigType.SERVER);
        FabricPlatform.INSTANCE.setServer(null);
    }

    /**
     * Sends the server configs to a client on another machine; an integrated server's owner shares the same values.
     */
    private static void syncServerConfigs(MinecraftServer server, ServerPlayer player) {
        if (server.isSingleplayerOwner(player.getGameProfile())) {
            return;
        }
        for (Map.Entry<String, byte[]> entry : ProjectEConfig.serverConfigContents().entrySet()) {
            FriendlyByteBuf payload = PacketByteBufs.create();
            payload.writeUtf(entry.getKey());
            payload.writeByteArray(entry.getValue());
            ServerPlayNetworking.send(player, CONFIG_SYNC, payload);
        }
    }
}
