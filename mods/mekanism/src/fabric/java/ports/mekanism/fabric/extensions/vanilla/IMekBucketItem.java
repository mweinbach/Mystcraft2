/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.material.Fluid;

/**
 * Forge's {@code BucketItem.getFluid}, injected into {@link BucketItem} on Fabric.
 */
public interface IMekBucketItem {

    default Fluid getFluid() {
        return ((BucketItem) this).content;
    }
}
