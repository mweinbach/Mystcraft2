package cofh.thermaldynamics.duct.attachments.filter;

import cofh.lib.fluid.FluidStack;

public interface IFilterFluid {

    boolean allowFluid(FluidStack fluid);

    IFilterFluid nullFilter = fluid -> true;

}
