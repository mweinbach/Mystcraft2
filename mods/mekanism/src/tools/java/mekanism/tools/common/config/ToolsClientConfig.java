package mekanism.tools.common.config;

import mekanism.common.config.BaseMekanismConfig;
import mekanism.common.config.value.CachedBooleanValue;
import mekanism.common.config.MekanismConfigSpec;
import mekanism.common.config.MekanismModConfig.Type;

public class ToolsClientConfig extends BaseMekanismConfig {

    private final MekanismConfigSpec configSpec;

    public final CachedBooleanValue displayDurabilityTooltips;

    public ToolsClientConfig() {
        MekanismConfigSpec.Builder builder = new MekanismConfigSpec.Builder();
        builder.comment("Mekanism Tools Client Config. This config only exists on the client").push("tools-client");
        this.displayDurabilityTooltips = CachedBooleanValue.wrap(this, builder.comment("Enable durability tooltips for Mekanism Tools gear.")
              .define("displayDurabilityTooltips", true));
        builder.pop();
        configSpec = builder.build();
    }

    @Override
    public String getFileName() {
        return "tools-client";
    }

    @Override
    public MekanismConfigSpec getConfigSpec() {
        return configSpec;
    }

    @Override
    public Type getConfigType() {
        return Type.CLIENT;
    }
}