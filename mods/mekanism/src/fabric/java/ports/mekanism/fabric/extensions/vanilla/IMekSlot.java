/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;

/**
 * Methods Forge adds to {@link Slot}, injected into it on Fabric. The background is stored by a mixin that also
 * returns it from {@link Slot#getNoItemIcon}.
 */
public interface IMekSlot {

    default int mekanism$getSlotIndex() {
        return ((Slot) this).getContainerSlot();
    }

    default Slot mekanism$setBackground(ResourceLocation atlas, ResourceLocation sprite) {
        throw new IllegalStateException("Slot mixin not applied");
    }
}
