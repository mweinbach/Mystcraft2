/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import java.util.function.Supplier;
import net.minecraft.core.Holder;

/**
 * Forge makes every {@link Holder} a {@link Supplier} of its value; on Fabric this is injected into the holder
 * implementations.
 */
public interface IMekHolder<T> extends Supplier<T> {

    @Override
    @SuppressWarnings("unchecked")
    default T get() {
        return ((Holder<T>) this).value();
    }
}
