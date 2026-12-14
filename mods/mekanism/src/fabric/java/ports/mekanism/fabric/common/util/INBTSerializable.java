/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.common.util;

import net.minecraft.nbt.Tag;

public interface INBTSerializable<T extends Tag> {

    T mekanism$serializeNBT();

    void mekanism$deserializeNBT(T nbt);
}
