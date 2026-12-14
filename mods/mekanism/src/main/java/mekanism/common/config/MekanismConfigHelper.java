package mekanism.common.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import mekanism.common.Mekanism;
import net.fabricmc.loader.api.FabricLoader;

public class MekanismConfigHelper {

    private MekanismConfigHelper() {
    }

    public static final Path CONFIG_DIR = createConfigDir();

    private static Path createConfigDir() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve(Mekanism.MOD_NAME);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create the " + Mekanism.MOD_NAME + " config directory", e);
        }
        return dir;
    }

    /**
     * Creates a mod config so that {@link MekanismConfigTracker} will track it and sync server configs from server to client.
     */
    public static void registerConfig(String modId, IMekanismConfig config) {
        MekanismConfigTracker.INSTANCE.trackConfig(new MekanismModConfig(modId, config));
    }
}
