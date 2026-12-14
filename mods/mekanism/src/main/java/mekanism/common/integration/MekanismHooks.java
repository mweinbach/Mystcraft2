package mekanism.common.integration;

import mekanism.common.integration.computer.computercraft.CCCapabilityHelper;
import mekanism.common.integration.curios.CuriosIntegration;
import mekanism.common.integration.gender.GenderCapabilityHelper;
import mekanism.common.integration.recipestages.RecipeStagesCompat;
import net.minecraftforge.eventbus.api.IEventBus;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Hooks for Mekanism. Use to grab items or blocks out of different mods.
 *
 * @author AidanBrady
 */
public final class MekanismHooks {

    public static final String CC_MOD_ID = "computercraft";
    public static final String CRAFTTWEAKER_MOD_ID = "crafttweaker";
    public static final String CURIOS_MODID = "curios";
    public static final String TRINKETS_MODID = "trinkets";
    public static final String DARK_MODE_EVERYWHERE_MODID = "darkmodeeverywhere";
    public static final String FLUX_NETWORKS_MOD_ID = "fluxnetworks";
    public static final String IC2_MOD_ID = "ic2";
    public static final String JEI_MOD_ID = "jei";
    public static final String JEITWEAKER_MOD_ID = "jeitweaker";
    public static final String OC2_MOD_ID = "oc2";
    public static final String PROJECTE_MOD_ID = "projecte";
    public static final String RECIPE_STAGES_MOD_ID = "recipestages";
    public static final String TOP_MOD_ID = "theoneprobe";
    public static final String WILDFIRE_GENDER_MOD_ID = "wildfire_gender";

    public boolean CCLoaded;
    public boolean CraftTweakerLoaded;
    public boolean CuriosLoaded;
    public boolean DMELoaded;
    public boolean FluxNetworksLoaded;
    public boolean IC2Loaded;
    public boolean JEILoaded;
    public boolean OC2Loaded;
    public boolean ProjectELoaded;
    public boolean RecipeStagesLoaded;
    public boolean TOPLoaded;
    public boolean WildfireGenderModLoaded;

    public void hookConstructor(final IEventBus bus) {
        CraftTweakerLoaded = FabricLoader.getInstance().isModLoaded(CRAFTTWEAKER_MOD_ID);
        if (CraftTweakerLoaded) {
            registerCrTContent(bus);
        }
        // Curios on Forge, Trinkets on Fabric. One flag: the shared lookups behave the same for either mod.
        // Listeners have to be registered during construction. Client setup can run alongside common setup.
        CuriosLoaded = FabricLoader.getInstance().isModLoaded(CURIOS_MODID) || FabricLoader.getInstance().isModLoaded(TRINKETS_MODID);
        if (CuriosLoaded) {
            CuriosIntegration.addListeners(bus);
            CuriosIntegration.installNative();
        }
        WildfireGenderModLoaded = FabricLoader.getInstance().isModLoaded(WILDFIRE_GENDER_MOD_ID);
    }

    public void hookCommonSetup() {
        FabricLoader modList = FabricLoader.getInstance();
        CCLoaded = modList.isModLoaded(CC_MOD_ID);
        DMELoaded = modList.isModLoaded(DARK_MODE_EVERYWHERE_MODID);
        IC2Loaded = modList.isModLoaded(IC2_MOD_ID);
        JEILoaded = modList.isModLoaded(JEI_MOD_ID);
        ProjectELoaded = modList.isModLoaded(PROJECTE_MOD_ID);
        RecipeStagesLoaded = modList.isModLoaded(RECIPE_STAGES_MOD_ID);
        TOPLoaded = modList.isModLoaded(TOP_MOD_ID);
        FluxNetworksLoaded = modList.isModLoaded(FLUX_NETWORKS_MOD_ID);
        if (RecipeStagesLoaded) {
            // Recipe Stages has only Forge builds. Its types stay in the Forge source set behind this shared facade.
            RecipeStagesCompat.load();
        }
        if (WildfireGenderModLoaded) {
            // Fabric registers with the Gender Mod here. Forge attaches the capability when a stack is created;
            // this also loads that adapter.
            GenderCapabilityHelper.registerCore();
        }
        if (CCLoaded) {
            CCCapabilityHelper.registerCCMathHelper();
            // Forge exposes the peripheral as a capability. Fabric's provider is a separate class so this shared
            // hook does not mention its types.
            registerFabricPeripherals();
        }
    }

    private static void registerCrTContent(IEventBus bus) {
        // Custom chemicals and robit skins come from #loader mekanismcontent scripts, which run inside Mekanism's first
        // registry event. The listener goes on CraftTweaker's own mod bus, a Forge type, so the Forge-only class is
        // resolved by name. Fabric has no such hook; see parity/19-crafttweaker.md.
        try {
            Class.forName("mekanism.common.integration.crafttweaker.content.ForgeCrTContentRegistration")
                  .getMethod("register", IEventBus.class).invoke(null, bus);
        } catch (ClassNotFoundException ignored) {
            // The Fabric JAR does not register CraftTweaker content.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("CraftTweaker is loaded but Mekanism's content registration failed to load", e);
        }
    }

    private static void registerFabricPeripherals() {
        try {
            Class.forName("mekanism.common.integration.computer.computercraft.FabricPeripheralProvider")
                  .getMethod("register").invoke(null);
        } catch (ClassNotFoundException ignored) {
            // The Forge JAR attaches the peripheral capability and does not contain the Fabric provider.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ComputerCraft is loaded but Mekanism's peripheral provider failed to load", e);
        }
    }

    /**
     * Port note: Forge's inter-mod messages to Dark Mode Everywhere and The One Probe are gone. Fabric has no IMC, and
     * neither mod reads Mekanism's messages on Fabric, so upstream's {@code sendDarkModeEverywhereIMC} and TOP provider
     * hand-off were dropped.
     */
    public void sendIMCMessages() {
        if (CuriosLoaded) {
            CuriosIntegration.sendIMC();
        }
        if (ProjectELoaded) {
            // NSS serializers and the recipe mappers are Forge-only. Resolving the helper by name keeps this shared
            // class free of ProjectE types. Fabric has no ProjectE mapper API.
            registerProjectESerializers();
        }
    }

    private static void registerProjectESerializers() {
        try {
            Class.forName("mekanism.common.integration.projecte.NSSHelper").getMethod("init").invoke(null);
        } catch (ClassNotFoundException ignored) {
            // The Fabric JAR does not contain the ProjectE mappers.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ProjectE is loaded but Mekanism's NSS serializers failed to load", e);
        }
    }

    public boolean computerCompatEnabled() {
        return CCLoaded || OC2Loaded;
    }
}
