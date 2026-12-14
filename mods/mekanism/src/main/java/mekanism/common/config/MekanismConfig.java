package mekanism.common.config;

import mekanism.common.Mekanism;

public class MekanismConfig {

    private MekanismConfig() {
    }

    public static final ClientConfig client = new ClientConfig();
    public static final CommonConfig common = new CommonConfig();
    public static final GeneralConfig general = new GeneralConfig();
    public static final GearConfig gear = new GearConfig();
    public static final StorageConfig storage = new StorageConfig();
    public static final TierConfig tiers = new TierConfig();
    public static final UsageConfig usage = new UsageConfig();
    public static final WorldConfig world = new WorldConfig();

    public static void registerConfigs() {
        String modId = Mekanism.MODID;
        MekanismConfigHelper.registerConfig(modId, client);
        MekanismConfigHelper.registerConfig(modId, common);
        MekanismConfigHelper.registerConfig(modId, general);
        MekanismConfigHelper.registerConfig(modId, gear);
        MekanismConfigHelper.registerConfig(modId, storage);
        MekanismConfigHelper.registerConfig(modId, tiers);
        MekanismConfigHelper.registerConfig(modId, usage);
        MekanismConfigHelper.registerConfig(modId, world);
    }
}