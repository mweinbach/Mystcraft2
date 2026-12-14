/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.additions.fabric;

import mekanism.additions.client.AdditionsClientRegistration;
import net.fabricmc.api.ClientModInitializer;

/**
 * Additions client entry: registers key bindings, entity renderers, model layers and color handlers through the
 * Fabric APIs instead of Forge's mod-bus registration events.
 */
public final class AdditionsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AdditionsClientRegistration.registerClientHooks();
    }
}
