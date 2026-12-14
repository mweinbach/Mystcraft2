/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import ports.mekanism.fabric.fluid.FluidType;
import ports.mekanism.fabric.fluid.FluidTypes;

/**
 * Methods Forge adds to {@link Fluid}, injected into it on Fabric. Every fluid, Mekanism's included, gets its type from
 * {@link FluidTypes#of}, which reads Fabric's fluid attributes.
 */
public interface IMekFluid {

    default FluidType getFluidType() {
        return FluidTypes.of((Fluid) this);
    }

    default float getExplosionResistance(FluidState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getExplosionResistance();
    }
}
