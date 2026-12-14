package cofh.thermaldynamics.duct.fluid;

import cofh.lib.fluid.FluidStack;
import cofh.lib.transfer.IFluidHandler;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.util.FluidHelper;
import net.minecraft.core.Direction;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Super-Laminar Fluiduct: fluid put in is pushed straight to the outputs on the grid once its small buffer is full.
 */
public class DuctUnitFluidSuper extends DuctUnitFluid {

    public DuctUnitFluidSuper(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    public GridFluidSuper createGrid() {

        return new GridFluidSuper(world());
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitFluid, GridFluid, Cache> adjDuct, byte side, byte oppositeSide) {

        Duct ductType = adjDuct.getDuctType();
        return (ductType == TDDucts.fluidSuper || ductType == TDDucts.fluidSuperOpaque) && super.canConnectToOtherDuct(adjDuct, side, oppositeSide);
    }

    @Override
    public IFluidHandler getFluidCapability(@Nullable Direction from) {

        if (!(this.grid instanceof GridFluidSuper)) {
            return IFluidHandler.EMPTY;
        }
        return new GridHandler(from) {

            @Override
            public int fill(FluidStack resource, FluidAction action) {

                if (grid instanceof GridFluidSuper gridFluidSuper && resource != null && !resource.isEmpty() && isOpen(from) && matchesFilter(from, resource)) {
                    return gridFluidSuper.sendFluid(resource, action.simulate());
                }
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

                if (grid != null && isOpen(from)) {
                    return FluidHelper.emptyIfNull(grid.myTank.drain(maxDrain, action.execute()));
                }
                return FluidStack.EMPTY;
            }
        };
    }

}
