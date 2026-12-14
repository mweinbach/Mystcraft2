/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

import ports.mekanism.fabric.client.model.geometry.BlockGeometryBakingContext;

/**
 * Forge's {@code BlockModel.customData} field, injected into {@link net.minecraft.client.renderer.block.model.BlockModel}
 * on Fabric as an accessor. The port's build rewrites Mekanism's field reads to this method.
 */
public interface IMekBlockModel {

    default BlockGeometryBakingContext getCustomData() {
        throw new IllegalStateException("BlockModel mixin not applied");
    }
}
