package cofh.thermaldynamics.duct.fluid;

import cofh.lib.fluid.FluidStack;
import cofh.thermaldynamics.util.FluidHelper;
import net.minecraft.core.Registry;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * A fluid grid's shared tank. 1.12 extended CoFH Core's {@code FluidTankCore} (Forge {@code FluidTank} semantics,
 * {@code null} when empty); the tank logic is inlined here.
 */
public class FluidTankGrid {

    public int fluidThroughput = 120;
    public int fluidPerDuct = 3000;
    public GridFluid myMaster;

    static final Map<String, Integer> fluidFlowrate = new HashMap<>();

    static {
        fluidFlowrate.put("steam", 600);
    }

    @Nullable
    protected FluidStack fluid;
    protected int capacity;

    public FluidTankGrid(int capacity, GridFluid theGrid) {

        this.capacity = capacity;
        myMaster = theGrid;
    }

    public void setCapacity(int capacity) {

        this.capacity = capacity;
        if (fluid != null) {
            fluid.setAmount(Math.min(fluid.getAmount(), capacity));
            if (fluid.isEmpty()) {
                fluid = null;
            }
        }
    }

    public int getCapacity() {

        return capacity;
    }

    @Nullable
    public FluidStack getFluid() {

        return fluid;
    }

    public int getFluidAmount() {

        return fluid == null ? 0 : fluid.getAmount();
    }

    public void setFluid(@Nullable FluidStack fluid) {

        fluid = FluidHelper.nullIfEmpty(fluid);
        if (fluid != null) {
            setFluidData(fluid);
        }
        this.fluid = fluid;
    }

    public int fill(@Nullable FluidStack resource, boolean doFill) {

        if (fluid == null && resource != null && !resource.isEmpty()) {
            setFluidData(resource);
        }
        return myMaster.trackIn(fillInternal(resource, doFill), !doFill);
    }

    private int fillInternal(@Nullable FluidStack resource, boolean doFill) {

        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        if (!doFill) {
            if (fluid == null) {
                return Math.min(capacity, resource.getAmount());
            }
            if (!fluid.isFluidEqual(resource)) {
                return 0;
            }
            return Math.max(0, Math.min(capacity - fluid.getAmount(), resource.getAmount()));
        }
        if (fluid == null) {
            int amount = Math.min(capacity, resource.getAmount());
            if (amount <= 0) {
                return 0;
            }
            fluid = new FluidStack(resource, amount);
            return amount;
        }
        if (!fluid.isFluidEqual(resource)) {
            return 0;
        }
        int filled = capacity - fluid.getAmount();
        if (filled <= 0) {
            return 0;
        }
        if (resource.getAmount() < filled) {
            fluid.grow(resource.getAmount());
            filled = resource.getAmount();
        } else {
            fluid.setAmount(capacity);
        }
        return filled;
    }

    @Nullable
    public FluidStack drain(@Nullable FluidStack resource, boolean doDrain) {

        if (resource == null || fluid == null || !resource.isFluidEqual(fluid)) {
            return null;
        }
        return drain(resource.getAmount(), doDrain);
    }

    @Nullable
    public FluidStack drain(int maxDrain, boolean doDrain) {

        if (fluid == null || maxDrain <= 0) {
            return null;
        }
        int drained = Math.min(maxDrain, fluid.getAmount());
        FluidStack stack = new FluidStack(fluid, drained);
        if (doDrain) {
            fluid.shrink(drained);
            if (fluid.getAmount() <= 0) {
                fluid = null;
            }
            myMaster.trackOut(drained, false);
        }
        return stack;
    }

    /**
     * Throughput and per-duct capacity from the fluid's viscosity (1,000 for water), as 1.12. Viscosity comes from
     * Fabric's fluid variant attributes.
     */
    public void setFluidData(FluidStack fluid) {

        if (fluid != null && !fluid.isEmpty()) {
            int viscosity = Math.max(FluidHelper.getViscosity(fluid), 100);
            fluidThroughput = Mth.clamp(120000 / viscosity, 80, 600);
            String name = Registry.FLUID.getKey(fluid.getFluid()).getPath();
            if (fluidFlowrate.containsKey(name)) {
                fluidThroughput = fluidFlowrate.get(name);
            }
            fluidThroughput *= myMaster.getThroughPutModifier();
            fluidPerDuct = Math.min(25 * fluidThroughput, myMaster.getMaxFluidPerDuct());
        }
        myMaster.fluidChanged();
    }

}
