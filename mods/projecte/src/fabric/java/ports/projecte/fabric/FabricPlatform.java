/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import ports.projecte.platform.ModMetadata;
import ports.projecte.platform.Platform;

/**
 * The Fabric implementation of the port's loader services.
 */
public final class FabricPlatform implements Platform.Backend {

    static final FabricPlatform INSTANCE = new FabricPlatform();

    @Nullable
    private volatile MinecraftServer server;

    private FabricPlatform() {
    }

    void setServer(@Nullable MinecraftServer server) {
        this.server = server;
    }

    @Override
    public String loaderName() {
        return "fabric";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Optional<ModMetadata> modMetadata(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> new ModMetadata(modId, container.getMetadata().getName(),
              container.getMetadata().getVersion().getFriendlyString(), container.getRootPaths()));
    }

    @Nullable
    @Override
    public MinecraftServer currentServer() {
        return server;
    }

    @Override
    public Path gameDirectory() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public List<ServerPlayer> trackingPlayers(Entity entity, boolean includeSelf) {
        List<ServerPlayer> players = new ArrayList<>(PlayerLookup.tracking(entity));
        if (includeSelf && entity instanceof ServerPlayer self && !players.contains(self)) {
            players.add(self);
        }
        return players;
    }

    @Override
    public List<ServerPlayer> trackingPlayers(LevelChunk chunk) {
        return List.copyOf(PlayerLookup.tracking((ServerLevel) chunk.getLevel(), chunk.getPos()));
    }
}
