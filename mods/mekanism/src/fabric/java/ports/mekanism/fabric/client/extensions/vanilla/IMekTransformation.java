/*
 * Mekanism 1.19.2 port - Fabric client model, render and extension support.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.client.extensions.vanilla;

import com.mojang.math.Transformation;
import net.minecraft.core.Direction;

/**
 * Methods Forge adds to {@link Transformation}, injected into it on Fabric.
 */
public interface IMekTransformation {

    private Transformation self() {
        return (Transformation) this;
    }

    default boolean mekanism$isIdentity() {
        return self().equals(Transformation.identity());
    }

    default Direction mekanism$rotateTransform(Direction facing) {
        return Direction.rotate(self().getMatrix(), facing);
    }
}
