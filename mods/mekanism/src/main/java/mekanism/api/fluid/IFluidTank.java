/*
 * Mekanism 1.19.2 port - Mekanism's own fluid API on Fabric.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.api.fluid;

import org.jetbrains.annotations.NotNull;
import mekanism.api.fluid.IFluidHandler.FluidAction;

public interface IFluidTank {

    @NotNull
    FluidStack getFluid();

    int getFluidAmount();

    int getCapacity();

    boolean isFluidValid(FluidStack stack);

    int fill(FluidStack resource, FluidAction action);

    @NotNull
    FluidStack drain(int maxDrain, FluidAction action);

    @NotNull
    FluidStack drain(FluidStack resource, FluidAction action);
}
