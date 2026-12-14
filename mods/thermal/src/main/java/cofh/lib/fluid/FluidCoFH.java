package cofh.lib.fluid;

import cofh.lib.util.DeferredRegisterCoFH;
import com.mojang.math.Vector3f;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import cofh.lib.util.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Not actually a Fluid but more of a fluid construction assistant.
 */
public abstract class FluidCoFH {

    public static final ResourceLocation WATER_OVERLAY = new ResourceLocation("block/water_overlay");
    public static final ResourceLocation UNDERWATER_LOCATION = new ResourceLocation("textures/misc/underwater.png");

    protected RegistryObject<FlowingFluidCoFH> stillFluid;
    protected RegistryObject<FlowingFluidCoFH> flowingFluid;

    protected RegistryObject<LiquidBlock> block;
    protected RegistryObject<Item> bucket;

    protected FlowingFluidCoFH.Properties properties;

    protected Vector3f particleColor = new Vector3f(1.0F, 1.0F, 1.0F);

    private static final List<FluidCoFH> ALL = new ArrayList<>();

    protected FluidCoFH() {

        ALL.add(this);
    }

    protected FluidCoFH(DeferredRegisterCoFH<Fluid> reg, String key) {

        ALL.add(this);
        stillFluid = reg.register(key, () -> new FlowingFluidCoFH.Source(fluidProperties()));
        flowingFluid = reg.register(flowing(key), () -> new FlowingFluidCoFH.Flowing(fluidProperties()));
    }

    protected FlowingFluidCoFH.Properties fluidProperties() {

        return new FlowingFluidCoFH.Properties(type(), stillFluid, flowingFluid);
    }

    protected abstract Supplier<FluidAttributes> type();

    public Supplier<FlowingFluidCoFH> still() {

        return stillFluid;
    }

    public Supplier<FlowingFluidCoFH> flowing() {

        return flowingFluid;
    }

    public Supplier<LiquidBlock> block() {

        return block;
    }

    public Supplier<Item> bucket() {

        return bucket;
    }

    public static List<FluidCoFH> all() {

        return Collections.unmodifiableList(ALL);
    }

    /**
     * Binds every CoFH fluid's attributes to its registered fluids. Call once, after registration.
     */
    public static void bindAll() {

        for (FluidCoFH fluid : ALL) {
            if (fluid.stillFluid != null && fluid.stillFluid.isPresent()) {
                fluid.type().get().bind(fluid.stillFluid.get(), fluid.flowingFluid != null && fluid.flowingFluid.isPresent() ? fluid.flowingFluid.get() : null);
            }
        }
    }

    public Supplier<FluidAttributes> attributes() {

        return type();
    }

    // region HELPERS
    public static String fluid(String fluid) {

        return fluid + "_fluid";
    }

    public static String flowing(String fluid) {

        return fluid + "_flowing";
    }

    public static String bucket(String fluid) {

        return fluid + "_bucket";
    }
    // endregion
}
