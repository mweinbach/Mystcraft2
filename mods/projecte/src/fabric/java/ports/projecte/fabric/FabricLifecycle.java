/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric;

import java.util.Set;
import moze_intel.projecte.PECore;
import moze_intel.projecte.config.PEConfigType;
import moze_intel.projecte.config.ProjectEConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import ports.projecte.lib.common.MinecraftForge;
import ports.projecte.lib.common.capabilities.RegisterCapabilitiesEvent;

/**
 * Runs ProjectE's setup in the order upstream's Forge loading stages did: content and listeners, capabilities, config,
 * common setup, then inter-mod messages (after client setup on a client).
 */
public final class FabricLifecycle {

    private FabricLifecycle() {
    }

    static void startCommon() {
        PECore.init();
        FabricTransfer.registerBlockEntityLookups(Set.of(PECore.MODID));
        MinecraftForge.EVENT_BUS.addListener(FabricPlayerInventory::attach);
        // Capabilities are name-keyed here and created on first use; this only names ProjectE's, as on Forge.
        PECore.registerCapabilities(new RegisterCapabilitiesEvent());
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ProjectEConfig.loadConfigs(PEConfigType.CLIENT);
        }
        ProjectEConfig.loadConfigs(PEConfigType.COMMON);
        PECore.commonSetup();
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            PECore.processIMC();
        }
    }

    /**
     * Called by the client once a GL context is current, just before the initial resource reload, where Forge finished
     * loading.
     */
    public static void finishClient() {
        PECore.processIMC();
    }
}
