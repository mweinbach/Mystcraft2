package cofh.thermal.integration.config;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import cofh.lib.config.ConfigValue;

import static cofh.lib.util.Utils.isModLoaded;
import static cofh.thermal.lib.common.ThermalFlags.setFlag;

public class ModSupportConfig implements IBaseConfig {

    protected final String modId;
    protected final String modName;

    private ConfigValue<Boolean> modSupport;

    public ModSupportConfig(String modId, String modName) {

        this.modId = modId;
        this.modName = modName;
    }

    @Override
    public void apply(ConfigBuilder builder) {

        modSupport = builder
                .comment("If TRUE, mod integration support for " + modName + " is enabled, if the mod is loaded.")
                .define(modName, true);
    }

    @Override
    public void refresh() {

        setFlag("mod_" + modId, () -> modSupport.get() && isModLoaded(modId));
    }

}
