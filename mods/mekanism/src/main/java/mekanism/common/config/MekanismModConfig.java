package mekanism.common.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileConfig;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import mekanism.common.Mekanism;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

/**
 * One of a Mekanism module's TOML config files. Server configs live in the normal config directory instead of the world's
 * {@code serverconfig} folder, so single player worlds share them and the server sends its copy to clients.
 * <p>
 * Port note: on Forge this extended FML's {@code ModConfig} and was tracked by FML's {@code ConfigTracker}; on Fabric the
 * file handling lives here and {@link MekanismConfigTracker} loads, unloads and syncs the files.
 */
public class MekanismModConfig {

    public enum Type {
        COMMON,
        CLIENT,
        SERVER;

        public String extension() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final IMekanismConfig mekanismConfig;
    private final String modId;
    private final String fileName;
    @Nullable
    private CommentedConfig configData;

    public MekanismModConfig(String modId, IMekanismConfig config) {
        this.mekanismConfig = config;
        this.modId = modId;
        this.fileName = Mekanism.MOD_NAME + "/" + config.getFileName() + ".toml";
    }

    public Type getType() {
        return mekanismConfig.getConfigType();
    }

    public String getFileName() {
        return fileName;
    }

    public MekanismConfigSpec getSpec() {
        return mekanismConfig.getConfigSpec();
    }

    public String getModId() {
        return modId;
    }

    @Nullable
    public CommentedConfig getConfigData() {
        return configData;
    }

    public Path getFullPath() {
        return configData instanceof FileConfig file ? file.getNioPath() : Path.of(fileName);
    }

    public void clearCache() {
        mekanismConfig.clearCache();
    }

    void setConfigData(@Nullable CommentedConfig configData) {
        this.configData = configData;
        getSpec().acceptConfig(configData);
        //Mekanism's cached values read the spec lazily, so any load, reload or unload clears them
        clearCache();
    }

    /**
     * Opens this config's file under the config directory. Unlike Forge, the port does not watch the file
     * for edits: changes apply when the file is next loaded. Server configs are asked for in the world's {@code serverconfig}
     * folder, as Forge does; Mekanism reroutes them to the normal config directory.
     */
    CommentedFileConfig read(Path configBasePath) {
        Path configPath = getPath(configBasePath).resolve(fileName);
        try {
            Files.createDirectories(configPath.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create the config directory for " + fileName, e);
        }
        CommentedFileConfig configData = CommentedFileConfig.builder(configPath)
              .sync()
              .preserveInsertionOrder()
              .writingMode(WritingMode.REPLACE)
              .build();
        configData.load();
        return configData;
    }

    void close(Path configBasePath) {
        if (configData instanceof CommentedFileConfig fileConfig) {
            fileConfig.close();
        }
    }

    /**
     * Replaces a server config's values with the copy the server sent.
     */
    void acceptSyncedConfig(byte[] bytes) {
        setConfigData(TomlFormat.instance().createParser().parse(new ByteArrayInputStream(bytes)));
    }

    private static Path getPath(Path configBasePath) {
        //Intercept server config path reading for Mekanism configs and reroute it to the normal config directory
        if (configBasePath.endsWith("serverconfig")) {
            return FabricLoader.getInstance().getConfigDir();
        }
        return configBasePath;
    }
}
