package cofh.thermal.integration;

import cofh.core.config.ConfigManager;
import cofh.thermal.integration.config.TIntConfig;
import cofh.thermal.integration.init.TIntBlocks;
import cofh.thermal.integration.init.TIntItems;

import static cofh.lib.util.constants.ModIds.ID_THERMAL_INTEGRATION;
import static cofh.thermal.lib.common.ThermalFlags.*;

/**
 * Thermal Integration. Port: constructed by {@code cofh.ThermalSuite} instead of Forge's {@code @Mod} loader, which also
 * loads its common config where Forge fired {@code NewRegistryEvent}. Only the integrations for mods that exist on
 * Fabric 1.19.2 are kept (see PARITY.md).
 */
public class ThermalIntegration {

    public static final ConfigManager COMPAT_CONFIG_MANAGER = new ConfigManager(ID_THERMAL_INTEGRATION);

    public ThermalIntegration() {

        setFeatureFlags();

        // Port: only mods with Fabric 1.19.2 releases (Create Fabric, Farmer's Delight Fabric, this repository's Mekanism
        // port, Redstone Arsenal in this jar). Biomes O' Plenty, Dyenamics, Immersive Engineering, Mystical Agriculture,
        // Quark, Refined Storage and Tinkers' Construct are Forge-only on 1.19.2; their recipes are not shipped.
        TIntConfig.addModConfig("create", "Create");
        TIntConfig.addModConfig("farmersdelight", "Farmer's Delight");
        TIntConfig.addModConfig("mekanism", "Mekanism");
        TIntConfig.addModConfig("redstone_arsenal", "Redstone Arsenal");

        COMPAT_CONFIG_MANAGER.addCommonConfig(new TIntConfig());

        TIntBlocks.register();
        TIntItems.register();
    }

    private void setFeatureFlags() {

        setFlag(FLAG_RESOURCE_STEEL, true);
        setFlag(FLAG_RESOURCE_ROSE_GOLD, true);
    }

    // region INITIALIZATION
    /**
     * Port: Forge's NewRegistryEvent, called by {@code cofh.ThermalSuite} after every module is constructed.
     */
    public void registrySetup() {

        COMPAT_CONFIG_MANAGER.setupCommon();
    }

    public void commonSetup() {

    }
    // endregion

}
