/*
 * Mekanism 1.19.2 port - native Fabric config.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.common.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jetbrains.annotations.Nullable;

/**
 * Every Mekanism module's config files, by type. The loader adapter loads client and common configs at startup and server
 * configs when a server starts, and sends the server's copies to clients.
 */
public final class MekanismConfigTracker {

    public static final MekanismConfigTracker INSTANCE = new MekanismConfigTracker();

    private final Map<String, MekanismModConfig> fileMap = new ConcurrentHashMap<>();
    private final Map<MekanismModConfig.Type, List<MekanismModConfig>> configSets = new EnumMap<>(MekanismModConfig.Type.class);

    private MekanismConfigTracker() {
        for (MekanismModConfig.Type type : MekanismModConfig.Type.values()) {
            configSets.put(type, new CopyOnWriteArrayList<>());
        }
    }

    public void trackConfig(MekanismModConfig config) {
        if (fileMap.putIfAbsent(config.getFileName(), config) != null) {
            throw new IllegalStateException("Config file " + config.getFileName() + " is already registered");
        }
        configSets.get(config.getType()).add(config);
    }

    public List<MekanismModConfig> configs(MekanismModConfig.Type type) {
        return List.copyOf(configSets.get(type));
    }

    public void loadConfigs(MekanismModConfig.Type type, Path configBasePath) {
        for (MekanismModConfig config : configSets.get(type)) {
            loadConfig(config, configBasePath);
        }
    }

    /**
     * Opens one config file. A second call leaves the already loaded file in place, so biome modifications can read
     * server values during {@code MinecraftServer} construction and the later server-starting load does not reopen it.
     * Values a remote server sent are not a file: if they were somehow not cleared, the file replaces them, so a world
     * opened afterwards never runs on another server's settings.
     */
    public void loadConfig(MekanismModConfig config, Path configBasePath) {
        if (config.getConfigData() instanceof CommentedFileConfig) {
            return;
        }
        if (config.getConfigData() != null) {
            config.setConfigData(null);
        }
        config.setConfigData(config.read(configBasePath));
    }

    public void unloadConfigs(MekanismModConfig.Type type, Path configBasePath) {
        for (MekanismModConfig config : configSets.get(type)) {
            if (config.getConfigData() != null) {
                config.close(configBasePath);
                config.setConfigData(null);
            }
        }
    }

    /**
     * The file contents of every loaded server config, keyed by file name, for sending to a client.
     */
    public Map<String, byte[]> syncConfigs() {
        Map<String, byte[]> result = new LinkedHashMap<>();
        for (MekanismModConfig config : configSets.get(MekanismModConfig.Type.SERVER)) {
            if (config.getConfigData() instanceof CommentedFileConfig fileConfig) {
                try {
                    result.put(config.getFileName(), Files.readAllBytes(fileConfig.getNioPath()));
                } catch (IOException e) {
                    throw new UncheckedIOException("Failed to read server config " + config.getFileName(), e);
                }
            }
        }
        return result;
    }

    public void receiveSyncedConfig(String fileName, byte[] bytes) {
        MekanismModConfig config = fileMap.get(fileName);
        if (config != null && config.getType() == MekanismModConfig.Type.SERVER) {
            config.acceptSyncedConfig(bytes);
        }
    }

    @Nullable
    public MekanismModConfig byFileName(String fileName) {
        return fileMap.get(fileName);
    }

    /**
     * Forgets the server values a client received, when it leaves the server.
     */
    public void clearSyncedConfigs() {
        List<MekanismModConfig> synced = new ArrayList<>();
        for (MekanismModConfig config : configSets.get(MekanismModConfig.Type.SERVER)) {
            if (config.getConfigData() != null && !(config.getConfigData() instanceof CommentedFileConfig)) {
                synced.add(config);
            }
        }
        for (MekanismModConfig config : synced) {
            config.setConfigData(null);
        }
    }
}
