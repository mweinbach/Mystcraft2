package mekanism.common.registration.impl;

import java.util.Objects;
import mekanism.api.annotations.ParametersAreNotNullByDefault;
import mekanism.api.providers.IFluidProvider;
import mekanism.common.registration.MekanismRegistryEntry;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import mekanism.common.registration.impl.FluidDeferredRegister.MekanismFluidType;

@ParametersAreNotNullByDefault
@MethodsReturnNonnullByDefault
public class FluidRegistryObject<TYPE extends MekanismFluidType, STILL extends Fluid, FLOWING extends Fluid, BLOCK extends LiquidBlock, BUCKET extends BucketItem>
      implements IFluidProvider {

    private TYPE fluidType;
    private MekanismRegistryEntry<STILL> stillRO;
    private MekanismRegistryEntry<FLOWING> flowingRO;
    private MekanismRegistryEntry<BLOCK> blockRO;
    private MekanismRegistryEntry<BUCKET> bucketRO;

    public TYPE getFluidType() {
        return fluidType;
    }

    public STILL getStillFluid() {
        return stillRO.get();
    }

    public FLOWING getFlowingFluid() {
        return flowingRO.get();
    }

    public BLOCK getBlock() {
        return blockRO.get();
    }

    public BUCKET getBucket() {
        return bucketRO.get();
    }

    //Make sure these update methods are package local as only the FluidDeferredRegister should be messing with them
    void updateFluidType(TYPE fluidType) {
        this.fluidType = Objects.requireNonNull(fluidType);
    }

    void updateStill(MekanismRegistryEntry<STILL> stillRO) {
        this.stillRO = Objects.requireNonNull(stillRO);
    }

    void updateFlowing(MekanismRegistryEntry<FLOWING> flowingRO) {
        this.flowingRO = Objects.requireNonNull(flowingRO);
    }

    void updateBlock(MekanismRegistryEntry<BLOCK> blockRO) {
        this.blockRO = Objects.requireNonNull(blockRO);
    }

    void updateBucket(MekanismRegistryEntry<BUCKET> bucketRO) {
        this.bucketRO = Objects.requireNonNull(bucketRO);
    }

    @Override
    public STILL getFluid() {
        //Default our fluid to being the still variant
        return getStillFluid();
    }
}