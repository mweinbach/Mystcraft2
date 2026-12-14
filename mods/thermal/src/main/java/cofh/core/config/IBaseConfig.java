package cofh.core.config;

import cofh.lib.config.ConfigBuilder;

public interface IBaseConfig {

    void apply(ConfigBuilder builder);

    default void refresh() {

    }

}
