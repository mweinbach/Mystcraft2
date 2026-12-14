package mekanism.common.registration.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;
import mekanism.common.Mekanism;
import mekanism.common.base.IChemicalConstant;
import mekanism.common.fluid.MekanismFlowingFluid;
import mekanism.common.fluid.MekanismFlowingFluid.Flowing;
import mekanism.common.fluid.MekanismFlowingFluid.Source;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FluidDeferredRegister {

    private static final ResourceLocation OVERLAY = new ResourceLocation("block/water_overlay");
    private static final ResourceLocation RENDER_OVERLAY = new ResourceLocation("textures/misc/underwater.png");
    private static final ResourceLocation LIQUID = Mekanism.rl("liquid/liquid");
    private static final ResourceLocation LIQUID_FLOW = Mekanism.rl("liquid/liquid_flow");
    //Copy of/based off of vanilla's lava/water bucket dispense behavior
    private static final DispenseItemBehavior BUCKET_DISPENSE_BEHAVIOR = new DefaultDispenseItemBehavior() {
        @NotNull
        @Override
        public ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack stack) {
            Level world = source.getLevel();
            DispensibleContainerItem bucket = (DispensibleContainerItem) stack.getItem();
            BlockPos pos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
            if (bucket.emptyContents(null, world, pos, null)) {
                bucket.checkExtraContent(null, world, stack, pos);
                return new ItemStack(Items.BUCKET);
            }
            return super.execute(source, stack);
        }
    };

    public static MekanismFluidType.Properties getMekBaseBuilder() {
        return MekanismFluidType.Properties.create()
              .fillSound(SoundEvents.BUCKET_FILL)
              .emptySound(SoundEvents.BUCKET_EMPTY);
    }

    private final List<FluidRegistryObject<? extends MekanismFluidType, ?, ?, ?, ?>> allFluids = new ArrayList<>();

    private final DeferredRegister<Fluid> fluidRegister;
    private final DeferredRegister<Block> blockRegister;
    private final DeferredRegister<Item> itemRegister;
    private final String modid;

    public FluidDeferredRegister(String modid) {
        this.modid = modid;
        blockRegister = DeferredRegister.create(ForgeRegistries.BLOCKS, modid);
        fluidRegister = DeferredRegister.create(ForgeRegistries.FLUIDS, modid);
        itemRegister = DeferredRegister.create(ForgeRegistries.ITEMS, modid);
    }

    public FluidRegistryObject<MekanismFluidType, Source, Flowing, LiquidBlock, BucketItem> registerLiquidChemical(IChemicalConstant constants) {
        int density = Math.round(constants.getDensity());
        return register(constants.getName(), properties -> properties
              .temperature(Math.round(constants.getTemperature()))
              .density(density)
              .viscosity(density)
              .lightLevel(constants.getLightLevel()), renderProperties -> renderProperties
              .tint(constants.getColor())
        );
    }

    public FluidRegistryObject<MekanismFluidType, Source, Flowing, LiquidBlock, BucketItem> register(String name, UnaryOperator<FluidTypeRenderProperties> renderProperties) {
        return register(name, UnaryOperator.identity(), renderProperties);
    }

    public FluidRegistryObject<MekanismFluidType, Source, Flowing, LiquidBlock, BucketItem> register(String name, UnaryOperator<MekanismFluidType.Properties> properties,
          UnaryOperator<FluidTypeRenderProperties> renderProperties) {
        return register(name, BucketItem::new, properties, renderProperties);
    }

    public <BUCKET extends BucketItem> FluidRegistryObject<MekanismFluidType, Source, Flowing, LiquidBlock, BUCKET> register(String name, BucketCreator<BUCKET> bucketCreator,
          UnaryOperator<MekanismFluidType.Properties> fluidProperties, UnaryOperator<FluidTypeRenderProperties> renderProperties) {
        return register(name, fluidProperties.apply(getMekBaseBuilder()), renderProperties.apply(FluidTypeRenderProperties.builder()), bucketCreator,
              MekanismFluidType::new);
    }

    public <TYPE extends MekanismFluidType, BUCKET extends BucketItem> FluidRegistryObject<TYPE, Source, Flowing, LiquidBlock, BUCKET> register(String name,
          MekanismFluidType.Properties properties, FluidTypeRenderProperties renderProperties, BucketCreator<BUCKET> bucketCreator,
          BiFunction<MekanismFluidType.Properties, FluidTypeRenderProperties, TYPE> fluidTypeCreator) {
        String flowingName = "flowing_" + name;
        String bucketName = name + "_bucket";
        //Set the translation string to the same as the block
        properties.descriptionId(Util.makeDescriptionId("block", new ResourceLocation(modid, name)));
        //Create the registry object and let the values init to null as before we actually call get on them, we will update the backing values
        FluidRegistryObject<TYPE, Source, Flowing, LiquidBlock, BUCKET> fluidRegistryObject = new FluidRegistryObject<>();
        //Pass in suppliers that are wrapped instead of direct references to the registry objects, so that when we update the registry object to
        // point to a new object it gets updated properly.
        MekanismFlowingFluid.Properties fluidProperties = new MekanismFlowingFluid.Properties(fluidRegistryObject::getFluidType, fluidRegistryObject::getStillFluid,
              fluidRegistryObject::getFlowingFluid).bucket(fluidRegistryObject::getBucket).block(fluidRegistryObject::getBlock);
        //Update the references to objects that are retrieved from the deferred registers
        fluidRegistryObject.updateFluidType(fluidTypeCreator.apply(properties, renderProperties));
        fluidRegistryObject.updateStill(fluidRegister.register(name, () -> new Source(fluidProperties)));
        fluidRegistryObject.updateFlowing(fluidRegister.register(flowingName, () -> new Flowing(fluidProperties)));
        fluidRegistryObject.updateBucket(itemRegister.register(bucketName, () -> bucketCreator.create(fluidRegistryObject.getStillFluid(),
              ItemDeferredRegister.getMekBaseProperties().stacksTo(1).craftRemainder(Items.BUCKET))));
        //Note: The block properties used here is a copy of the ones for water
        fluidRegistryObject.updateBlock(blockRegister.register(name, () -> new LiquidBlock(fluidRegistryObject.getStillFluid(),
              BlockBehaviour.Properties.of(Material.WATER).noCollission().strength(100.0F).noLootTable())));
        allFluids.add(fluidRegistryObject);
        return fluidRegistryObject;
    }

    public void register(IEventBus bus) {
        blockRegister.register(bus);
        fluidRegister.register(bus);
        itemRegister.register(bus);
    }

    public List<FluidRegistryObject<? extends MekanismFluidType, ?, ?, ?, ?>> getAllFluids() {
        return Collections.unmodifiableList(allFluids);
    }

    public void registerBucketDispenserBehavior() {
        for (FluidRegistryObject<?, ?, ?, ?, ?> fluidRO : getAllFluids()) {
            DispenserBlock.registerBehavior(fluidRO.getBucket(), BUCKET_DISPENSE_BEHAVIOR);
        }
    }

    @FunctionalInterface
    public interface BucketCreator<BUCKET extends BucketItem> {

        BUCKET create(Fluid fluid, Properties builder);
    }

    public static class FluidTypeRenderProperties {

        private ResourceLocation stillTexture = LIQUID;
        private ResourceLocation flowingTexture = LIQUID_FLOW;
        //For now all our fluids use the same "overlay" for being against glass as vanilla water.
        private ResourceLocation overlayTexture = OVERLAY;
        private ResourceLocation renderOverlayTexture = RENDER_OVERLAY;
        private int color = 0xFFFFFFFF;

        private FluidTypeRenderProperties() {
        }

        public static FluidTypeRenderProperties builder() {
            return new FluidTypeRenderProperties();
        }

        public FluidTypeRenderProperties texture(ResourceLocation still, ResourceLocation flowing) {
            this.stillTexture = still;
            this.flowingTexture = flowing;
            return this;
        }

        public FluidTypeRenderProperties texture(ResourceLocation still, ResourceLocation flowing, ResourceLocation overlay) {
            this.stillTexture = still;
            this.flowingTexture = flowing;
            this.overlayTexture = overlay;
            return this;
        }

        public FluidTypeRenderProperties renderOverlay(ResourceLocation renderOverlay) {
            this.renderOverlayTexture = renderOverlay;
            return this;
        }

        public FluidTypeRenderProperties tint(int color) {
            this.color = color;
            return this;
        }
    }

    /**
     * The properties of one of Mekanism's fluids. Forge kept these in a registered {@code FluidType}; on Fabric they are
     * Mekanism's own, handed to Fabric's {@link net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes} (name,
     * sounds, light, temperature, viscosity, lighter than air), to the Fluid Physics library (swimming, drowning, pushing)
     * and, on the client, to Fabric's fluid render handlers.
     */
    public static class MekanismFluidType {

        private final String descriptionId;
        private final double motionScale;
        private final boolean canPushEntity;
        private final boolean canSwim;
        private final boolean canDrown;
        private final float fallDistanceModifier;
        private final boolean canExtinguish;
        private final boolean canConvertToSource;
        private final boolean supportsBoating;
        @Nullable
        private final BlockPathTypes pathType;
        @Nullable
        private final BlockPathTypes adjacentPathType;
        @Nullable
        private final SoundEvent fillSound;
        @Nullable
        private final SoundEvent emptySound;
        private final int lightLevel;
        private final int density;
        private final int temperature;
        private final int viscosity;
        private final ResourceLocation stillTexture;
        private final ResourceLocation flowingTexture;
        private final ResourceLocation overlayTexture;
        private final ResourceLocation renderOverlayTexture;
        private final int color;

        public MekanismFluidType(MekanismFluidType.Properties properties, FluidTypeRenderProperties renderProperties) {
            this.descriptionId = properties.descriptionId;
            this.motionScale = properties.motionScale;
            this.canPushEntity = properties.canPushEntity;
            this.canSwim = properties.canSwim;
            this.canDrown = properties.canDrown;
            this.fallDistanceModifier = properties.fallDistanceModifier;
            this.canExtinguish = properties.canExtinguish;
            this.canConvertToSource = properties.canConvertToSource;
            this.supportsBoating = properties.supportsBoating;
            this.pathType = properties.pathType;
            this.adjacentPathType = properties.adjacentPathType;
            this.fillSound = properties.fillSound;
            this.emptySound = properties.emptySound;
            this.lightLevel = properties.lightLevel;
            this.density = properties.density;
            this.temperature = properties.temperature;
            this.viscosity = properties.viscosity;
            this.stillTexture = renderProperties.stillTexture;
            this.flowingTexture = renderProperties.flowingTexture;
            this.overlayTexture = renderProperties.overlayTexture;
            this.renderOverlayTexture = renderProperties.renderOverlayTexture;
            this.color = renderProperties.color;
        }

        public String getDescriptionId() {
            return descriptionId;
        }

        public Component getDescription() {
            return Component.translatable(descriptionId);
        }

        public double getMotionScale() {
            return motionScale;
        }

        public boolean canPushEntity() {
            return canPushEntity;
        }

        public boolean canSwim() {
            return canSwim;
        }

        public boolean canDrown() {
            return canDrown;
        }

        public float getFallDistanceModifier() {
            return fallDistanceModifier;
        }

        public boolean canExtinguish() {
            return canExtinguish;
        }

        public boolean canConvertToSource() {
            return canConvertToSource;
        }

        public boolean supportsBoating() {
            return supportsBoating;
        }

        @Nullable
        public BlockPathTypes getPathType() {
            return pathType;
        }

        @Nullable
        public BlockPathTypes getAdjacentPathType() {
            return adjacentPathType;
        }

        @Nullable
        public SoundEvent getFillSound() {
            return fillSound;
        }

        @Nullable
        public SoundEvent getEmptySound() {
            return emptySound;
        }

        public int getLightLevel() {
            return lightLevel;
        }

        public int getDensity() {
            return density;
        }

        public int getTemperature() {
            return temperature;
        }

        /**
         * Viscosity on Forge's scale, where water is 1000.
         */
        public int getViscosity() {
            return viscosity;
        }

        public boolean isLighterThanAir() {
            return density <= 0;
        }

        //For use in datagen
        public ResourceLocation getStillTexture() {
            return stillTexture;
        }

        public ResourceLocation getFlowingTexture() {
            return flowingTexture;
        }

        public ResourceLocation getOverlayTexture() {
            return overlayTexture;
        }

        public ResourceLocation getRenderOverlayTexture() {
            return renderOverlayTexture;
        }

        public int getTintColor() {
            return color;
        }

        /**
         * Builds {@link MekanismFluidType}s. The defaults are those of Forge 1.19.2's {@code FluidType.Properties}, which
         * upstream Mekanism started from.
         */
        public static final class Properties {

            private String descriptionId;
            private double motionScale = 0.014D;
            private boolean canPushEntity = true;
            private boolean canSwim = true;
            private boolean canDrown = true;
            private float fallDistanceModifier = 0.5F;
            private boolean canExtinguish;
            private boolean canConvertToSource;
            private boolean supportsBoating;
            @Nullable
            private BlockPathTypes pathType = BlockPathTypes.WATER;
            @Nullable
            private BlockPathTypes adjacentPathType = BlockPathTypes.WATER_BORDER;
            @Nullable
            private SoundEvent fillSound;
            @Nullable
            private SoundEvent emptySound;
            private int lightLevel;
            private int density = 1000;
            private int temperature = 300;
            private int viscosity = 1000;

            private Properties() {
            }

            public static Properties create() {
                return new Properties();
            }

            public Properties descriptionId(String descriptionId) {
                this.descriptionId = descriptionId;
                return this;
            }

            public Properties motionScale(double motionScale) {
                this.motionScale = motionScale;
                return this;
            }

            public Properties canPushEntity(boolean canPushEntity) {
                this.canPushEntity = canPushEntity;
                return this;
            }

            public Properties canSwim(boolean canSwim) {
                this.canSwim = canSwim;
                return this;
            }

            public Properties canDrown(boolean canDrown) {
                this.canDrown = canDrown;
                return this;
            }

            public Properties fallDistanceModifier(float fallDistanceModifier) {
                this.fallDistanceModifier = fallDistanceModifier;
                return this;
            }

            public Properties canExtinguish(boolean canExtinguish) {
                this.canExtinguish = canExtinguish;
                return this;
            }

            public Properties canConvertToSource(boolean canConvertToSource) {
                this.canConvertToSource = canConvertToSource;
                return this;
            }

            public Properties supportsBoating(boolean supportsBoating) {
                this.supportsBoating = supportsBoating;
                return this;
            }

            public Properties pathType(@Nullable BlockPathTypes pathType) {
                this.pathType = pathType;
                return this;
            }

            public Properties adjacentPathType(@Nullable BlockPathTypes adjacentPathType) {
                this.adjacentPathType = adjacentPathType;
                return this;
            }

            public Properties fillSound(@Nullable SoundEvent fillSound) {
                this.fillSound = fillSound;
                return this;
            }

            public Properties emptySound(@Nullable SoundEvent emptySound) {
                this.emptySound = emptySound;
                return this;
            }

            public Properties lightLevel(int lightLevel) {
                this.lightLevel = lightLevel;
                return this;
            }

            public Properties density(int density) {
                this.density = density;
                return this;
            }

            public Properties temperature(int temperature) {
                this.temperature = temperature;
                return this;
            }

            public Properties viscosity(int viscosity) {
                this.viscosity = viscosity;
                return this;
            }
        }
    }
}
