package cofh.uneffectual;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Port: Forge's {@code ForgeConfigSpec} CLIENT config is a CoFH {@link IBaseConfig} loaded by
 * {@link Uneffectual#CONFIG_MANAGER} from {@code config/uneffectual-client.toml} (the file Forge used).
 */
public class Config implements IBaseConfig {

    @Override
    public void apply(ConfigBuilder builder) {

        effects = builder
                .comment("The list of effect icons to hide. For example, 'minecraft:night_vision' or 'cofh_core:chilled'")
                .define("Hidden Effects", new ArrayList<>());
    }

    public static List<String> getEffects() {

        // Port: TOML lists are untyped; entries are read as strings instead of failing on a non-string entry.
        return effects == null ? Collections.emptyList() : effects.get().stream().map(String::valueOf).toList();
    }

    private static Supplier<? extends List<?>> effects;

}
