package cofh.redstonearsenal.config;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;

import java.util.function.Supplier;

import static cofh.lib.util.Constants.FALSE;

/**
 * Port: the option is kept so the config file matches upstream's; like upstream, nothing reads it (Fabric has one
 * item energy API, see {@code RSAEnergyHelper}).
 */
public class RSAConfig implements IBaseConfig {

    @Override
    public void apply(ConfigBuilder builder) {

        builder.push("Global Options");

        boolStandaloneRedstoneFlux = builder
                .comment("If TRUE, Redstone Flux will act as its own energy system and will NOT be interoperable with 'Forge Energy' - only enable this if you absolutely know what you are doing and want the Thermal Series to use a unique energy system.")
                .define("Standalone Redstone Flux", boolStandaloneRedstoneFlux);

        builder.pop();
    }

    // region CONFIG VARIABLES
    private Supplier<Boolean> boolStandaloneRedstoneFlux = FALSE;
    // endregion
}
