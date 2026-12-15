package cofh.nonvflash;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;

/**
 * Port: Forge's {@code ForgeConfigSpec} CLIENT config is a CoFH {@link IBaseConfig} loaded by
 * {@link NoNVFlash#CONFIG_MANAGER} from {@code config/no_nv_flash-client.toml} (the file Forge used).
 */
public class Config implements IBaseConfig {

    @Override
    public void apply(ConfigBuilder builder) {

        NoNVFlash.fadeOut = builder
                .comment("If TRUE, Night Vision brightness will gradually fade over a number of ticks instead of abruptly stopping.")
                .define("Fade Out", true);

        NoNVFlash.fadeTicks = builder
                .comment("If the fade out option is enabled (TRUE), adjust this value to change the duration of the fade.")
                .defineInRange("Fade Out Ticks", 20, 10, 200);

        NoNVFlash.maxBrightness = builder
                .comment("Adjust this value to change the default brightness of the Night Vision effect. Setting this to 0 will effectively disable it.")
                .defineInRange("Max Brightness", 1.0, 0.0, 1.0);
    }

}
