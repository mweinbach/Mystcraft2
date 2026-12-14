/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.material.FluidState;
import ports.mekanism.fabric.fluid.FluidType;

/**
 * Methods Forge adds to {@link FluidState}, injected into it on Fabric. Each one asks the state's fluid.
 */
public interface IMekFluidState {

    private FluidState self() {
        return (FluidState) this;
    }

    default FluidType getFluidType() {
        return self().getType().getFluidType();
    }

    default float getExplosionResistance(BlockGetter level, BlockPos pos, Explosion explosion) {
        return self().getType().getExplosionResistance(self(), level, pos, explosion);
    }
}
