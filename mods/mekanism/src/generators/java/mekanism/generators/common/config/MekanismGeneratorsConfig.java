package mekanism.generators.common.config;

import mekanism.common.config.MekanismConfigHelper;
import mekanism.generators.common.MekanismGenerators;

public class MekanismGeneratorsConfig {

    private MekanismGeneratorsConfig() {
    }

    public static final GeneratorsConfig generators = new GeneratorsConfig();
    public static final GeneratorsGearConfig gear = new GeneratorsGearConfig();
    public static final GeneratorsStorageConfig storageConfig = new GeneratorsStorageConfig();

    public static void registerConfigs() {
        String modId = MekanismGenerators.MODID;
        MekanismConfigHelper.registerConfig(modId, generators);
        MekanismConfigHelper.registerConfig(modId, gear);
        MekanismConfigHelper.registerConfig(modId, storageConfig);
    }
}