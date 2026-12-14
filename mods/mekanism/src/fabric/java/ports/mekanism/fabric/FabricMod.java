/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import mekanism.common.Mekanism;
import net.fabricmc.api.ModInitializer;
import mekanism.common.capabilities.CapabilityAttachEvents;
import ports.mekanism.platform.Platform;

/**
 * The Fabric main entrypoint: constructs Mekanism and runs it through its common loading stages.
 */
public final class FabricMod implements ModInitializer {

    @Override
    public void onInitialize() {
        Platform.install(FabricPlatform.INSTANCE);
        FabricGameEvents.register();
        CapabilityAttachEvents.ENTITY.register(FabricPlayerInventory::attach);
        FabricLifecycle.addMod(Mekanism.MODID, Mekanism::new);
        // Other module jars register themselves and call tryStart. With only the core jar installed, this is the start.
        FabricLifecycle.tryStart();
        FabricWorldgen.register();
    }
}
