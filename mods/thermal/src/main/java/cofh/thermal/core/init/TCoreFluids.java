package cofh.thermal.core.init;

import cofh.thermal.core.fluid.*;
import net.minecraft.world.item.ItemStack;
import cofh.lib.fluid.FluidStack;
import cofh.lib.fluid.FlowingFluidCoFH;

import java.util.function.Supplier;

import static cofh.core.util.helpers.FluidHelper.BOTTLE_DRAIN_MAP;
import static cofh.core.util.helpers.FluidHelper.BOTTLE_FILL_MAP;
import static cofh.lib.util.Constants.BOTTLE_VOLUME;
import static cofh.thermal.core.ThermalCore.ITEMS;

public class TCoreFluids {

    private TCoreFluids() {

    }

    public static void register() {

        REDSTONE_FLUID = RedstoneFluid.instance().still();
        GLOWSTONE_FLUID = GlowstoneFluid.instance().still();
        ENDER_FLUID = EnderFluid.instance().still();

        SAP_FLUID = SapFluid.instance().still();
        SYRUP_FLUID = SyrupFluid.instance().still();
        RESIN_FLUID = ResinFluid.instance().still();
        TREE_OIL_FLUID = TreeOilFluid.instance().still();
        LATEX_FLUID = LatexFluid.instance().still();

        CREOSOTE_FLUID = CreosoteFluid.instance().still();
        CRUDE_OIL_FLUID = CrudeOilFluid.instance().still();
        HEAVY_OIL_FLUID = HeavyOilFluid.instance().still();
        LIGHT_OIL_FLUID = LightOilFluid.instance().still();
        REFINED_FUEL_FLUID = RefinedFuelFluid.instance().still();
    }

    public static void setup() {

        BOTTLE_DRAIN_MAP.put(ITEMS.get("syrup_bottle"), (stack -> new FluidStack(SYRUP_FLUID.get(), BOTTLE_VOLUME)));

        BOTTLE_FILL_MAP.put(fluid -> fluid.getFluid().equals(SYRUP_FLUID.get()), fluid -> new ItemStack(ITEMS.get("syrup_bottle")));

        // TODO: Flammability
        //        FireBlock fire = (FireBlock) Blocks.FIRE;
        //        fire.setFlammable(CrudeOilFluid.instance().block().get(), 5, 10);
    }

    public static Supplier<FlowingFluidCoFH> REDSTONE_FLUID;
    public static Supplier<FlowingFluidCoFH> GLOWSTONE_FLUID;
    public static Supplier<FlowingFluidCoFH> ENDER_FLUID;

    public static Supplier<FlowingFluidCoFH> SAP_FLUID;
    public static Supplier<FlowingFluidCoFH> SYRUP_FLUID;
    public static Supplier<FlowingFluidCoFH> RESIN_FLUID;
    public static Supplier<FlowingFluidCoFH> TREE_OIL_FLUID;
    public static Supplier<FlowingFluidCoFH> LATEX_FLUID;

    public static Supplier<FlowingFluidCoFH> CREOSOTE_FLUID;
    public static Supplier<FlowingFluidCoFH> CRUDE_OIL_FLUID;
    public static Supplier<FlowingFluidCoFH> HEAVY_OIL_FLUID;
    public static Supplier<FlowingFluidCoFH> LIGHT_OIL_FLUID;
    public static Supplier<FlowingFluidCoFH> REFINED_FUEL_FLUID;

}
