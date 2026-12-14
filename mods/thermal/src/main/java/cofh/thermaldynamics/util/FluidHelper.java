package cofh.thermaldynamics.util;

import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.network.FriendlyByteBuf;

import javax.annotation.Nullable;

/**
 * The parts of CoFH Core 1.12's {@code FluidHelper} the ducts used. 1.12 represented "no fluid" with {@code null};
 * the duct code keeps doing so and converts at {@link FluidStack#EMPTY} boundaries. Fluid properties come from
 * Fabric's {@link FluidVariantAttributes}, which cover every mod's fluids.
 */
public final class FluidHelper {

    private FluidHelper() {

    }

    public static boolean isFluidEqualOrNull(@Nullable FluidStack a, @Nullable FluidStack b) {

        return a == null || b == null || a.isEmpty() || b.isEmpty() || a.isFluidEqual(b);
    }

    public static boolean isFluidEqual(@Nullable FluidStack a, @Nullable FluidStack b) {

        return a != null && b != null && a.isFluidEqual(b);
    }

    @Nullable
    public static FluidStack nullIfEmpty(@Nullable FluidStack stack) {

        return stack == null || stack.isEmpty() ? null : stack;
    }

    public static FluidStack emptyIfNull(@Nullable FluidStack stack) {

        return stack == null ? FluidStack.EMPTY : stack;
    }

    public static int getFluidLuminosity(@Nullable FluidStack stack) {

        return stack == null || stack.isEmpty() ? 0 : FluidVariantAttributes.getLuminance(stack.variant());
    }

    /** Temperature in kelvin; water is 300. */
    public static int getTemperature(@Nullable FluidStack stack) {

        return stack == null || stack.isEmpty() ? 300 : FluidVariantAttributes.getTemperature(stack.variant());
    }

    /**
     * Viscosity on Forge's scale (water 1,000, lava 6,000), which 1.12's flow rates use. Fabric's scale makes water 5.
     */
    public static int getViscosity(@Nullable FluidStack stack) {

        if (stack == null || stack.isEmpty()) {
            return 1000;
        }
        if (FluidAttributes.isCoFH(stack.getFluid())) {
            return FluidAttributes.of(stack.getFluid()).getViscosity(stack);
        }
        return FluidVariantAttributes.getViscosity(stack.variant(), null) * 200;
    }

    public static boolean isGaseous(@Nullable FluidStack stack) {

        return stack != null && !stack.isEmpty() && FluidVariantAttributes.isLighterThanAir(stack.variant());
    }

    public static void writeFluid(FriendlyByteBuf buf, @Nullable FluidStack stack) {

        emptyIfNull(stack).writeToPacket(buf);
    }

    @Nullable
    public static FluidStack readFluid(FriendlyByteBuf buf) {

        return nullIfEmpty(FluidStack.readFromPacket(buf));
    }

}
