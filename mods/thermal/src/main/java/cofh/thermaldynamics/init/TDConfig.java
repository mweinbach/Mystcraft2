package cofh.thermaldynamics.init;

import cofh.core.config.ConfigManager;
import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.duct.attachments.servo.ServoBase;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.function.Supplier;

/**
 * Thermal Dynamics 1.12's config files ({@code cofh/thermaldynamics/common.cfg} and {@code client.cfg}) as CoFH
 * Core TOML files: {@code config/thermaldynamics-server.toml} and {@code config/thermaldynamics-client.toml}. They
 * are loaded when the module is constructed, before its blocks and items register, so the cover tab option and the
 * transfer rates take effect like 1.12's pre-init config.
 */
public final class TDConfig {

    public static final ConfigManager CONFIG_MANAGER = new ConfigManager(ThermalDynamics.MOD_ID);

    /** {@code Duct.Recipes.UseFluidTransposer}: Fluid Encapsulator recipes when true, crafting with buckets when false. */
    public static boolean useFluidTransposer = true;
    /** {@code Attachment.Cover.Recipe}. */
    public static boolean enableCoverRecipes = true;

    private TDConfig() {

    }

    public static void load() {

        CONFIG_MANAGER.addServerConfig(SERVER).addClientConfig(CLIENT);
        CONFIG_MANAGER.setupServer();
        CONFIG_MANAGER.setupClient();
        // {"condition": "thermaldynamics:config", "option": "UseFluidTransposer"}: true when the boolean option is on.
        ResourceConditions.register(new ResourceLocation(ThermalDynamics.MOD_ID, "config"), json -> switch (GsonHelper.getAsString(json, "option")) {
            case "UseFluidTransposer" -> useFluidTransposer;
            case "CoverRecipe" -> enableCoverRecipes;
            default -> throw new IllegalArgumentException("Unknown Thermal Dynamics config option " + GsonHelper.getAsString(json, "option"));
        });
    }

    static final IBaseConfig SERVER = new IBaseConfig() {

        private Supplier<Boolean> showDebugInfo;
        private Supplier<Integer> baseTransfer;
        private final Supplier<Boolean>[] servoRedstone = newArray();
        private Supplier<Boolean> coverRecipe;
        private Supplier<Boolean> transposer;

        @SuppressWarnings ("unchecked")
        private static Supplier<Boolean>[] newArray() {

            return new Supplier[ServoBase.NAMES.length];
        }

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("General");
            showDebugInfo = builder.comment("If TRUE, Ducts will display debug information where applicable.").define("ShowDebugInfo", TDProps.showDebugInfo);
            builder.pop();

            builder.push("Duct").push("Energy");
            baseTransfer = builder.comment("Adjust this value to change the amount of Energy (in RF/t) that can be received by a Leadstone Fluxduct. This base value will scale with duct level.")
                    .defineInRange("BaseTransfer", GridEnergy.XFER_BASE, GridEnergy.XFER_MIN, GridEnergy.XFER_MAX);
            builder.pop();
            builder.push("Recipes");
            transposer = builder.comment("If TRUE, Redstone, Signalum and Resonant Fluxducts, Impulse Itemducts and Linking Viaducts are filled in the Fluid Encapsulator (1.12: Fluid Transposer). If FALSE, they are crafted with a bucket of the fluid instead.")
                    .define("UseFluidTransposer", true);
            builder.pop(2);

            builder.push("Attachment");
            builder.push("Servo");
            for (int i = 0; i < ServoBase.NAMES.length; i++) {
                String name = ServoBase.NAMES[i];
                builder.push(Character.toUpperCase(name.charAt(0)) + name.substring(1));
                servoRedstone[i] = builder.comment("If TRUE, this Servo's redstone control can be changed in its GUI; if FALSE, it always needs a redstone signal.")
                        .define("RedstoneControl", ServoBase.canAlterRS(i));
                builder.pop();
            }
            builder.pop();
            builder.push("Cover");
            coverRecipe = builder.comment("If TRUE, Covers can be crafted from a Structuralduct and a block.").define("Recipe", true);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            TDProps.showDebugInfo = showDebugInfo.get();
            GridEnergy.setBaseTransfer(baseTransfer.get());
            for (int i = 0; i < servoRedstone.length; i++) {
                ServoBase.setCanAlterRS(i, servoRedstone[i].get());
            }
            enableCoverRecipes = coverRecipe.get();
            useFluidTransposer = transposer.get();
        }
    };

    static final IBaseConfig CLIENT = new IBaseConfig() {

        private Supplier<Double> innerScale;
        private Supplier<Double> largeInnerScale;
        private Supplier<Boolean> coverTab;
        private Supplier<Boolean> coversInEmi;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Render");
            innerScale = builder.comment("This value affects the size of the inner duct model, such as fluids. Lower it if you experience texture z-fighting.")
                    .defineInRange("InnerModelScaling", 0.99, 0.50, 0.99);
            largeInnerScale = builder.comment("This value affects the size of the inner duct model, such as fluids, on the large (octagonal) ducts. Lower it if you experience texture z-fighting.")
                    .defineInRange("LargeInnerModelScaling", 0.99, 0.50, 0.99);
            builder.pop();
            builder.push("Interface");
            coverTab = builder.comment("If TRUE, Thermal Dynamics Covers will have a Creative Tab. Requires a restart.").define("ItemsInCommonTab", TDProps.enableCoverCreativeTab);
            coversInEmi = builder.comment("If TRUE, Thermal Dynamics Covers will be shown in EMI (1.12: CoversInJEI). If FALSE, only the Stone Cover is listed; every cover recipe stays in the Covers category.").define("CoversInEMI", TDProps.showCoversInEmi);
            builder.pop();
        }

        @Override
        public void refresh() {

            TDProps.smallInnerModelScaling = innerScale.get().floatValue();
            TDProps.largeInnerModelScaling = largeInnerScale.get().floatValue();
            TDProps.enableCoverCreativeTab = coverTab.get();
            TDProps.showCoversInEmi = coversInEmi.get();
        }
    };

}
