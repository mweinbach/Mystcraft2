/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's {@code Explosion.getExploder}, injected into {@link Explosion} on Fabric.
 */
public interface IMekExplosion {

    @Nullable
    default Entity getExploder() {
        return ((Explosion) this).source;
    }
}
