package cofh;

import cofh.archersparadox.ArchersParadox;
import cofh.core.CoFHCore;
import cofh.ensorcellation.Ensorcellation;
import cofh.lib.fluid.FluidCoFH;
import cofh.lib.transfer.FabricTransfer;
import cofh.lib.util.DeferredRegisterCoFH;
import cofh.lib.util.ServerHelper;
import cofh.thermal.core.ThermalCore;
import cofh.thermal.dynamics.ThermalDynamics;
import cofh.thermal.expansion.ThermalExpansion;
import cofh.thermal.cultivation.ThermalCultivation;
import cofh.thermal.foundation.ThermalFoundation;
import cofh.thermal.innovation.ThermalInnovation;
import cofh.thermal.integration.ThermalIntegration;
import cofh.thermal.locomotion.ThermalLocomotion;
import cofh.redstonearsenal.RedstoneArsenal;
import cofh.toolscomplement.ToolsComplement;
import net.fabricmc.api.ModInitializer;

/**
 * Fabric entrypoint for the whole suite. Forge loaded CoFH Core, Thermal Core, Foundation, Expansion, Dynamics,
 * Innovation, Cultivation and Locomotion as
 * separate mods; here one jar constructs them in dependency order, registers everything they queued, then runs each
 * module's setup.
 */
public class ThermalSuite implements ModInitializer {

    static CoFHCore coreModule;
    static ThermalCore thermalModule;
    static ThermalFoundation foundationModule;
    static ThermalExpansion expansionModule;
    static ThermalDynamics dynamicsModule;
    static ThermalInnovation innovationModule;
    static ThermalCultivation cultivationModule;
    static ThermalLocomotion locomotionModule;
    static ToolsComplement toolsComplementModule;
    static ThermalIntegration integrationModule;
    static ArchersParadox archersParadoxModule;
    static Ensorcellation ensorcellationModule;
    static RedstoneArsenal redstoneArsenalModule;
    static cofh.thermaldynamics.ThermalDynamics legacyDynamicsModule;

    @Override
    public void onInitialize() {

        ServerHelper.register();

        coreModule = new CoFHCore();
        thermalModule = new ThermalCore();
        foundationModule = new ThermalFoundation();
        expansionModule = new ThermalExpansion();
        dynamicsModule = new ThermalDynamics();
        innovationModule = new ThermalInnovation();
        cultivationModule = new ThermalCultivation();
        locomotionModule = new ThermalLocomotion();
        toolsComplementModule = new ToolsComplement();
        integrationModule = new ThermalIntegration();
        archersParadoxModule = new ArchersParadox();
        ensorcellationModule = new Ensorcellation();
        redstoneArsenalModule = new RedstoneArsenal();
        legacyDynamicsModule = new cofh.thermaldynamics.ThermalDynamics();

        CoFHCore.CONFIG_MANAGER.setupCommon();
        ThermalCore.CONFIG_MANAGER.setupCommon();
        integrationModule.registrySetup();
        CoFHCore.CONFIG_MANAGER.setupClient();
        ThermalCore.CONFIG_MANAGER.setupClient();

        DeferredRegisterCoFH.registerAll();
        FluidCoFH.bindAll();
        FabricTransfer.register();
        FabricTransfer.registerItems();
        ensorcellationModule.registerOverrides();

        CoFHCore.CONFIG_MANAGER.setupServer();
        ThermalCore.CONFIG_MANAGER.setupServer();
        ArchersParadox.CONFIG_MANAGER.setupServer();
        Ensorcellation.CONFIG_MANAGER.setupServer();
        RedstoneArsenal.CONFIG_MANAGER.setupServer();

        coreModule.commonSetup();
        thermalModule.commonSetup();
        foundationModule.commonSetup();
        expansionModule.commonSetup();
        dynamicsModule.commonSetup();
        innovationModule.commonSetup();
        cultivationModule.commonSetup();
        locomotionModule.commonSetup();
        toolsComplementModule.commonSetup();
        integrationModule.commonSetup();
        archersParadoxModule.commonSetup();
        ensorcellationModule.commonSetup();
        redstoneArsenalModule.commonSetup();
        legacyDynamicsModule.commonSetup();
    }

}
