/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.renderer.block.model.ItemOverrides;

/**
 * Forge's {@code ItemOverrides.getOverrides}, injected into {@link ItemOverrides} on Fabric.
 */
public interface IMekItemOverrides {

    default ImmutableList<ItemOverrides.BakedOverride> getOverrides() {
        return ImmutableList.copyOf(((ItemOverrides) this).overrides);
    }
}
