package cofh.core.config;

import cofh.lib.config.ConfigBuilder;

import java.util.ArrayList;
import java.util.List;

public class ConfigGroup implements IBaseConfig {

    List<IBaseConfig> subConfigs = new ArrayList<>();

    public ConfigGroup addSubconfig(IBaseConfig config) {

        subConfigs.add(config);
        return this;
    }

    @Override
    public void apply(ConfigBuilder builder) {

        for (IBaseConfig cfg : subConfigs) {
            cfg.apply(builder);
        }
    }

}
