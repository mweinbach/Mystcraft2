/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

import net.minecraft.client.resources.model.ModelBakery;

/**
 * Forge's {@code ModelManager.getModelBakery}, injected into {@link net.minecraft.client.resources.model.ModelManager}
 * on Fabric. A mixin keeps the bakery of the last reload and implements this.
 */
public interface IMekModelManager {

    default ModelBakery getModelBakery() {
        throw new IllegalStateException("ModelManager mixin not applied");
    }
}
