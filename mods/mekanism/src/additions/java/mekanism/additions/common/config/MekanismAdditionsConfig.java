package mekanism.additions.common.config;

import mekanism.common.config.MekanismConfigHelper;
import mekanism.additions.common.MekanismAdditions;

public class MekanismAdditionsConfig {

    private MekanismAdditionsConfig() {
    }

    public static final AdditionsConfig additions = new AdditionsConfig();
    public static final AdditionsClientConfig client = new AdditionsClientConfig();

    public static void registerConfigs() {
        String modId = MekanismAdditions.MODID;
        MekanismConfigHelper.registerConfig(modId, client);
        MekanismConfigHelper.registerConfig(modId, additions);
    }
}