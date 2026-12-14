package moze_intel.projecte.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import moze_intel.projecte.PECore;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

/**
 * ProjectE's config files, all in {@code config/ProjectE}. Upstream kept its "server" config there too instead of in each
 * world, so one file serves every world; it is still loaded only while a server runs, and a dedicated server sends it
 * to joining clients, which use the server's values until they disconnect.
 */
public class ProjectEConfig {

	public static final Path CONFIG_DIR;
	public static final ServerConfig server = new ServerConfig();
	public static final CommonConfig common = new CommonConfig();
	public static final ClientConfig client = new ClientConfig();

	private static final List<IPEConfig> CONFIGS = new CopyOnWriteArrayList<>();
	private static final Map<IPEConfig, CommentedFileConfig> FILES = new LinkedHashMap<>();
	private static boolean serverConfigsLoaded;

	static {
		CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve(PECore.MODNAME);
		try {
			Files.createDirectories(CONFIG_DIR);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to create directory " + CONFIG_DIR, e);
		}
	}

	public static void register() {
		registerConfig(server);
		registerConfig(common);
		registerConfig(client);
	}

	/**
	 * Tracks a config so it loads with the others of its type and, for server configs, syncs to clients. A server
	 * config registered while a server runs loads immediately.
	 */
	public static synchronized void registerConfig(IPEConfig config) {
		CONFIGS.add(config);
		if (config.getConfigType() == PEConfigType.SERVER && serverConfigsLoaded) {
			load(config);
		}
	}

	/**
	 * Opens every config file of the given type, writing defaults and comments where needed.
	 */
	public static synchronized void loadConfigs(PEConfigType type) {
		if (type == PEConfigType.SERVER) {
			serverConfigsLoaded = true;
		}
		for (IPEConfig config : CONFIGS) {
			if (config.getConfigType() == type && !FILES.containsKey(config)) {
				load(config);
			}
		}
	}

	private static synchronized void load(IPEConfig config) {
		Path path = CONFIG_DIR.resolve(config.getFileName() + ".toml");
		CommentedFileConfig file = CommentedFileConfig.builder(path)
				.sync()
				.preserveInsertionOrder()
				.writingMode(WritingMode.REPLACE)
				.build();
		file.load();
		FILES.put(config, file);
		setConfig(config, file);
	}

	/**
	 * Closes every config file of the given type; its values can no longer be read.
	 */
	public static synchronized void unloadConfigs(PEConfigType type) {
		if (type == PEConfigType.SERVER) {
			serverConfigsLoaded = false;
		}
		FILES.entrySet().removeIf(entry -> {
			if (entry.getKey().getConfigType() != type) {
				return false;
			}
			entry.getValue().close();
			setConfig(entry.getKey(), null);
			return true;
		});
	}

	/**
	 * @return The file contents of every loaded server config, keyed by file name, for sending to a client.
	 */
	public static synchronized Map<String, byte[]> serverConfigContents() {
		Map<String, byte[]> result = new LinkedHashMap<>();
		FILES.forEach((config, file) -> {
			if (config.getConfigType() == PEConfigType.SERVER) {
				try {
					result.put(config.getFileName(), Files.readAllBytes(file.getNioPath()));
				} catch (IOException e) {
					throw new UncheckedIOException("Failed to read server config " + config.getFileName(), e);
				}
			}
		});
		return result;
	}

	/**
	 * Uses the values a server sent for one of its configs, until {@link #clearSyncedConfigs()}.
	 */
	public static synchronized void acceptSyncedConfig(String fileName, byte[] contents) {
		for (IPEConfig config : CONFIGS) {
			if (config.getConfigType() == PEConfigType.SERVER && config.getFileName().equals(fileName) && !FILES.containsKey(config)) {
				setConfig(config, TomlFormat.instance().createParser().parse(new ByteArrayInputStream(contents)));
			}
		}
	}

	/**
	 * Forgets the server values a client received, when it leaves the server.
	 */
	public static synchronized void clearSyncedConfigs() {
		for (IPEConfig config : CONFIGS) {
			if (config.getConfigType() == PEConfigType.SERVER && !FILES.containsKey(config) && config.isLoaded()) {
				setConfig(config, null);
			}
		}
	}

	private static void setConfig(IPEConfig config, @Nullable CommentedConfig data) {
		config.getConfigSpec().setConfig(data);
		//Clear our cached values on load, reload and unload, so values cached before the initial load are fixed
		config.clearCache(false);
	}
}
