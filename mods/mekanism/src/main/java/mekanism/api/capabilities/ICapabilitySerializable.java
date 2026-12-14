/*
 * Mekanism 1.19.2 port - Mekanism's own capability API on Fabric.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.api.capabilities;

import net.minecraft.nbt.Tag;
import ports.mekanism.fabric.common.util.INBTSerializable;

public interface ICapabilitySerializable<T extends Tag> extends ICapabilityProvider, INBTSerializable<T> {
}
