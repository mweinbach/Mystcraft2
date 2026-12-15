package cofh;

import cofh.lib.client.fluid.FluidRenderRegistration;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Client entrypoint: each module's client setup, after {@link ThermalSuite} has registered everything.
 */
@Environment (EnvType.CLIENT)
public class ThermalSuiteClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        FluidRenderRegistration.registerAll();
        cofh.lib.client.RenderLayers.register();

        ThermalSuite.coreModule.clientSetup();
        ThermalSuite.thermalModule.clientSetup();
        ThermalSuite.foundationModule.clientSetup();
        ThermalSuite.expansionModule.clientSetup();
        ThermalSuite.innovationModule.clientSetup();
        ThermalSuite.cultivationModule.clientSetup();
        ThermalSuite.locomotionModule.clientSetup();
        ThermalSuite.archersParadoxModule.clientSetup();
        ThermalSuite.ensorcellationModule.clientSetup();
        ThermalSuite.redstoneArsenalModule.clientSetup();
        ThermalSuite.legacyDynamicsModule.clientSetup();
        ThermalSuite.legacyFoundationModule.clientSetup();
        ThermalSuite.legacyExpansionModule.clientSetup();
        ThermalSuite.uneffectualModule.clientSetup();
    }

}
