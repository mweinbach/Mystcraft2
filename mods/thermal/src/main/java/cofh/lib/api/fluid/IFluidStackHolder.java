package cofh.lib.api.fluid;

import cofh.lib.fluid.FluidStack;

import javax.annotation.Nonnull;

public interface IFluidStackHolder {

    @Nonnull
    FluidStack getFluidStack();

    int getAmount();

    boolean isEmpty();

}
