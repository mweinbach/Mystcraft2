package mekanism.tools.common.config;

import mekanism.common.config.MekanismConfigHelper;
import mekanism.tools.common.MekanismTools;

public class MekanismToolsConfig {

    private MekanismToolsConfig() {
    }

    public static final ToolsConfig tools = new ToolsConfig();
    public static final ToolsClientConfig toolsClient = new ToolsClientConfig();

    public static void registerConfigs() {
        String modId = MekanismTools.MODID;
        MekanismConfigHelper.registerConfig(modId, tools);
        MekanismConfigHelper.registerConfig(modId, toolsClient);
    }
}