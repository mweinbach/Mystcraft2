package cofh.lib.transfer;

import cofh.lib.fluid.FluidStack;

import javax.annotation.Nonnull;

/**
 * CoFH's internal tank interface. Amounts are millibuckets. Thermal's own machines, cells and ducts talk to each other
 * through it; at block and item boundaries {@link FabricTransfer} adapts it to and from the Fabric Transfer API.
 */
public interface IFluidHandler {

    enum FluidAction {
        EXECUTE, SIMULATE;

        public boolean execute() {

            return this == EXECUTE;
        }

        public boolean simulate() {

            return this == SIMULATE;
        }
    }

    /** A handler with no tanks. */
    IFluidHandler EMPTY = new IFluidHandler() {

        @Override
        public int getTanks() {

            return 0;
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {

            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {

            return 0;
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {

            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {

            return 0;
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {

            return FluidStack.EMPTY;
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {

            return FluidStack.EMPTY;
        }
    };

    int getTanks();

    @Nonnull
    FluidStack getFluidInTank(int tank);

    int getTankCapacity(int tank);

    boolean isFluidValid(int tank, @Nonnull FluidStack stack);

    int fill(FluidStack resource, FluidAction action);

    @Nonnull
    FluidStack drain(FluidStack resource, FluidAction action);

    @Nonnull
    FluidStack drain(int maxDrain, FluidAction action);

}
