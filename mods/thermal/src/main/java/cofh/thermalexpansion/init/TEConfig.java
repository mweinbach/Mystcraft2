package cofh.thermalexpansion.init;

import cofh.core.config.ConfigManager;
import cofh.core.config.IBaseConfig;
import cofh.thermalexpansion.ThermalExpansionLegacy;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Thermal Expansion 1.12's {@code common.cfg}/{@code client.cfg} as CoFH Core TOML files,
 * {@code config/thermalexpansion-server.toml} and {@code config/thermalexpansion-client.toml}. Each part adds its own
 * sections ({@link #addServer}/{@link #addClient}) while it registers; the files load after every part has registered.
 * Boolean options a part names with {@link #addCondition} are also resource conditions:
 * {@code {"condition": "thermalexpansion:config", "option": "<name>"}}.
 */
public final class TEConfig {

    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ThermalExpansionLegacy.MOD_ID);

    private static final Map<String, BooleanSupplier> CONDITIONS = new HashMap<>();

    private TEConfig() {

    }

    public static void addServer(IBaseConfig config) {

        CONFIG_MANAGER.addServerConfig(config);
    }

    public static void addClient(IBaseConfig config) {

        CONFIG_MANAGER.addClientConfig(config);
    }

    public static void addCondition(String option, BooleanSupplier value) {

        CONDITIONS.put(option, value);
    }

    public static void load() {

        CONFIG_MANAGER.setupServer();
        CONFIG_MANAGER.setupClient();
        ResourceConditions.register(new ResourceLocation(ThermalExpansionLegacy.MOD_ID, "config"), json -> {
            String option = GsonHelper.getAsString(json, "option");
            BooleanSupplier value = CONDITIONS.get(option);
            if (value == null) {
                throw new IllegalArgumentException("Unknown Thermal Expansion config option " + option);
            }
            return value.getAsBoolean();
        });
    }

}
