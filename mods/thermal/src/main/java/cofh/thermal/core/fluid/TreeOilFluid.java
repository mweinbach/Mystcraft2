package cofh.thermal.core.fluid;

import cofh.lib.fluid.FluidCoFH;
import cofh.thermal.lib.common.ThermalItemGroups;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FlowingFluidCoFH;
import cofh.lib.util.RegistryObject;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static cofh.thermal.core.ThermalCore.*;
import static cofh.thermal.lib.common.ThermalIDs.ID_FLUID_TREE_OIL;

public class TreeOilFluid extends FluidCoFH {

    private static TreeOilFluid INSTANCE;

    public static TreeOilFluid instance() {

        if (INSTANCE == null) {
            INSTANCE = new TreeOilFluid();
        }
        return INSTANCE;
    }

    protected TreeOilFluid() {

        super(FLUIDS, ID_FLUID_TREE_OIL);

        bucket = ITEMS.register(bucket(ID_FLUID_TREE_OIL), () -> new BucketItem(stillFluid.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).tab(ThermalItemGroups.THERMAL_ITEMS)));
    }

    @Override
    protected FlowingFluidCoFH.Properties fluidProperties() {

        return new FlowingFluidCoFH.Properties(type(), stillFluid, flowingFluid).bucket(bucket);
    }

    @Override
    protected Supplier<FluidAttributes> type() {

        return TYPE;
    }

    public static final Supplier<FluidAttributes> TYPE = FluidAttributes.lazy(() -> new FluidAttributes(FluidAttributes.Properties.create()
            .density(900)
            .viscosity(1200)
            .sound(FluidAttributes.SoundAction.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(FluidAttributes.SoundAction.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {

        @Override
        public void initializeClient(Consumer<IFluidRenderInfo> consumer) {

            consumer.accept(new IFluidRenderInfo() {

                private static final ResourceLocation
                        STILL = new ResourceLocation("thermal:block/fluids/tree_oil_still"),
                        FLOW = new ResourceLocation("thermal:block/fluids/tree_oil_flow");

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
