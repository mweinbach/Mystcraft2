package cofh.core.config;

import cofh.core.util.ProxyUtils;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.config.ConfigSpec;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Collects a mod's config sections and loads them from {@code config/<modid>-<type>.toml}.
 * <p>
 * Forge kept "server" configs per world and synced them to clients. Fabric has no such system, so server configs are
 * read from the global config folder like common configs, on both sides.
 */
public class ConfigManager {

    protected final String modId;

    protected List<IBaseConfig> commonSubConfigs = new ArrayList<>();
    protected List<IBaseConfig> serverSubConfigs = new ArrayList<>();
    protected List<IBaseConfig> clientSubConfigs = new ArrayList<>();

    protected boolean commonInit = false;
    protected boolean clientInit = false;
    protected boolean serverInit = false;

    protected ConfigSpec commonSpec;
    protected ConfigSpec clientSpec;
    protected ConfigSpec serverSpec;

    public ConfigManager(String modId) {

        this.modId = modId;
    }

    public synchronized ConfigManager addCommonConfig(IBaseConfig config) {

        commonSubConfigs.add(config);
        return this;
    }

    public synchronized ConfigManager addClientConfig(IBaseConfig config) {

        clientSubConfigs.add(config);
        return this;
    }

    public synchronized ConfigManager addServerConfig(IBaseConfig config) {

        serverSubConfigs.add(config);
        return this;
    }

    public void setupCommon() {

        if (!commonInit) {
            commonSpec = build(commonSubConfigs);
            load(commonSpec, "common");
            commonInit = true;
            refreshCommonConfig();
        }
    }

    public void setupClient() {

        if (ProxyUtils.isClient() && !clientInit) {
            clientSpec = build(clientSubConfigs);
            load(clientSpec, "client");
            clientInit = true;
            refreshClientConfig();
        }
    }

    public void setupServer() {

        if (!serverInit) {
            serverSpec = build(serverSubConfigs);
            load(serverSpec, "server");
            serverInit = true;
            refreshServerConfig();
        }
    }

    public boolean isClientInit() {

        return clientInit;
    }

    public boolean isServerInit() {

        return serverInit;
    }

    public ConfigSpec getServerSpec() {

        return serverSpec;
    }

    public ConfigSpec getClientSpec() {

        return clientSpec;
    }

    protected ConfigSpec build(List<IBaseConfig> configs) {

        ConfigBuilder builder = new ConfigBuilder();
        for (IBaseConfig cfg : configs) {
            cfg.apply(builder);
        }
        return builder.build();
    }

    protected void load(ConfigSpec spec, String type) {

        if (spec.isEmpty()) {
            return;
        }
        Path path = FabricLoader.getInstance().getConfigDir().resolve(String.format(Locale.ROOT, "%s-%s.toml", modId, type));
        spec.load(path);
    }

    protected void refreshCommonConfig() {

        commonSubConfigs.forEach(IBaseConfig::refresh);
    }

    protected void refreshServerConfig() {

        serverSubConfigs.forEach(IBaseConfig::refresh);
    }

    protected void refreshClientConfig() {

        clientSubConfigs.forEach(IBaseConfig::refresh);
    }

}
