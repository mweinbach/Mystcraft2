/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import mekanism.common.event.MekanismCommonEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.world.level.storage.LevelResource;
import ports.mekanism.lib.common.MinecraftForge;
import ports.mekanism.fabric.common.world.MekanismChunkManager;
import mekanism.common.config.MekanismConfigTracker;
import mekanism.common.config.MekanismModConfig;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Server lifecycle work the port's loader layer needs (server configs, persistent chunk tickets) and the level load and unload
 * events. Mekanism's game listeners register on Fabric API callbacks and {@link MekanismCommonEvents} themselves.
 */
public final class FabricGameEvents {

    public static final ResourceLocation CONFIG_SYNC = new ResourceLocation("mekanism", "fabric_config_sync");
    private static final ResourceLocation AFTER_MODS = new ResourceLocation("mekanism", "after_mods");

    private FabricGameEvents() {
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(FabricGameEvents::serverStarting);
        // Mekanism's own stop listeners clear caches that may still need the server or its configs, so unloading those comes last,
        // as it came after Forge's ServerStoppedEvent.
        ServerLifecycleEvents.SERVER_STOPPED.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_MODS);
        ServerLifecycleEvents.SERVER_STOPPED.register(AFTER_MODS, FabricGameEvents::serverStopped);
        ServerWorldEvents.LOAD.register((server, level) -> {
            MekanismChunkManager.reinstatePersistentChunks(level);
            MekanismCommonEvents.LEVEL_LOAD.invoker().onLevelChange(level);
        });
        ServerWorldEvents.UNLOAD.register((server, level) -> MekanismCommonEvents.LEVEL_UNLOAD.invoker().onLevelChange(level));

        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> syncServerConfigs(handler, sender));
        // The client answers every config query; the login waits for the answers, then goes on.
        ServerLoginNetworking.registerGlobalReceiver(CONFIG_SYNC, (server, handler, understood, buf, synchronizer, responseSender) -> {
        });
    }

    /**
     * Posts a game event on the port's Forge event bus. Only client events and capability attachment still go through it.
     */
    public static boolean post(ports.mekanism.lib.eventbus.api.Event event) {
        return MinecraftForge.EVENT_BUS.post(event);
    }

    private static void serverStarting(MinecraftServer server) {
        FabricPlatform.INSTANCE.setServer(server);
        Path serverConfigs = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
        copyDefaultServerConfigs(serverConfigs);
        MekanismConfigTracker.INSTANCE.loadConfigs(MekanismModConfig.Type.SERVER, serverConfigs);
    }

    private static void serverStopped(MinecraftServer server) {
        MekanismConfigTracker.INSTANCE.unloadConfigs(MekanismModConfig.Type.SERVER, server.getWorldPath(LevelResource.ROOT).resolve("serverconfig"));
        FabricPlatform.INSTANCE.setServer(null);
    }

    /**
     * Forge seeds a world's server configs from {@code defaultconfigs/} the first time the world loads.
     */
    private static void copyDefaultServerConfigs(Path serverConfigs) {
        Path defaults = FabricLoader.getInstance().getGameDir().resolve("defaultconfigs");
        for (MekanismModConfig config : MekanismConfigTracker.INSTANCE.configs(MekanismModConfig.Type.SERVER)) {
            Path source = defaults.resolve(config.getFileName());
            Path target = serverConfigs.resolve(config.getFileName());
            if (Files.isRegularFile(source) && !Files.exists(target)) {
                try {
                    Files.createDirectories(target.getParent());
                    Files.copy(source, target);
                } catch (IOException e) {
                    throw new UncheckedIOException("Failed to copy the default config " + source, e);
                }
            }
        }
    }

    /**
     * Sends the server configs to a client on another machine during login, as Forge's handshake does, one query per
     * file. The client applies them before it handles any play packet, so nothing it runs in the world can read a
     * server config before it arrives. A client in the same process as the server (the integrated server's owner) shares
     * the server's config objects and gets nothing.
     */
    private static void syncServerConfigs(ServerLoginPacketListenerImpl handler, PacketSender sender) {
        if (handler.connection.isMemoryConnection()) {
            return;
        }
        for (Map.Entry<String, byte[]> entry : MekanismConfigTracker.INSTANCE.syncConfigs().entrySet()) {
            FriendlyByteBuf payload = PacketByteBufs.create();
            payload.writeUtf(entry.getKey());
            payload.writeByteArray(entry.getValue());
            sender.sendPacket(CONFIG_SYNC, payload);
        }
    }
}
