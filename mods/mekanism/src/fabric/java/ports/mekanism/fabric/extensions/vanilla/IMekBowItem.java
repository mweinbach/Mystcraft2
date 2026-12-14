/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.world.entity.projectile.AbstractArrow;

/**
 * Forge's {@code BowItem.customArrow}, injected into {@link net.minecraft.world.item.BowItem} on Fabric.
 */
public interface IMekBowItem {

    default AbstractArrow customArrow(AbstractArrow arrow) {
        return arrow;
    }
}
