package cofh.core.fluid;

import cofh.lib.fluid.FluidCoFH;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FlowingFluidCoFH;
import cofh.lib.util.RegistryObject;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static cofh.core.CoFHCore.FLUIDS;
import static cofh.core.util.references.CoreIDs.ID_FLUID_HONEY;

public class HoneyFluid extends FluidCoFH {

    private static HoneyFluid INSTANCE;

    public static HoneyFluid create() {

        if (INSTANCE == null) {
            INSTANCE = new HoneyFluid();
        }
        return INSTANCE;
    }

    protected HoneyFluid() {

        super(FLUIDS, ID_FLUID_HONEY);
    }

    @Override
    protected FlowingFluidCoFH.Properties fluidProperties() {

        return new FlowingFluidCoFH.Properties(type(), stillFluid, flowingFluid);
    }

    @Override
    protected Supplier<FluidAttributes> type() {

        return TYPE;
    }

    public static final Supplier<FluidAttributes> TYPE = FluidAttributes.lazy(() -> new FluidAttributes(FluidAttributes.Properties.create()
            .density(1500)
            .viscosity(1000000)
            .sound(FluidAttributes.SoundAction.BUCKET_FILL, SoundEvents.BOTTLE_FILL)
            .sound(FluidAttributes.SoundAction.BUCKET_EMPTY, SoundEvents.BOTTLE_EMPTY)) {

        @Override
        public void initializeClient(Consumer<IFluidRenderInfo> consumer) {

            consumer.accept(new IFluidRenderInfo() {

                private static final ResourceLocation
                        STILL = new ResourceLocation("cofh_core:block/fluids/honey_still"),
                        FLOW = new ResourceLocation("cofh_core:block/fluids/honey_flow");

                @Override
                public ResourceLocation getStillTexture() {

                    return STILL;
                }

                @Override
                public ResourceLocation getFlowingTexture() {

                    return FLOW;
                }

            });
        }
    });

}
