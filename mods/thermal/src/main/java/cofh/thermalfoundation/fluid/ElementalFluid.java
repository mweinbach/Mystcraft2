package cofh.thermalfoundation.fluid;

import cofh.lib.client.fluid.IFluidRenderInfo;
import cofh.lib.fluid.FlowingFluidCoFH;
import cofh.lib.fluid.FluidAttributes;
import cofh.lib.fluid.FluidCoFH;
import cofh.thermalfoundation.init.TFLegacyItems;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Vector3f;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static cofh.thermalfoundation.ThermalFoundationLegacy.*;

/**
 * One of Thermal Foundation 1.12's elemental fluids ({@code BlockFluidCore}/{@code BlockFluidInteractive} subclasses
 * such as {@code BlockFluidPyrotheum}): a still and flowing fluid ({@code thermalfoundation:<name>},
 * {@code <name>_flowing}), its block ({@code fluid_<name>}, 1.12's registry name) and a bucket ({@code <name>_bucket};
 * 1.12 used Forge's universal bucket). Built on CoFH's modern fluid helpers, so attributes, Fabric transfer
 * attributes, rendering, fog and (unless turned off) entity physics through the Fluid Physics library come from
 * {@link FluidCoFH} and {@link FluidAttributes}.
 * <p>
 * 1.12 ran a fluid's world effects in {@code updateTick}, which Forge scheduled when the fluid was placed or a
 * neighbour changed; vanilla 1.19 schedules a fluid tick at the same moments, so {@link #beforeFlow} runs there.
 */
public abstract class ElementalFluid extends FluidCoFH {

    /**
     * The 1.12 properties of a fluid. {@code levels} is 1.12's quanta per block (how far it spreads), {@code tickRate}
     * its {@code setTickRate}, {@code hardness} its block hardness.
     */
    public record Spec(String name, int light, int density, int viscosity, int temperature, Rarity rarity, int levels,
                       int tickRate, float hardness, MaterialColor mapColor, Vector3f particleColor, boolean canDrown,
                       boolean entityPhysics, float fogEnd) {

    }

    public final Spec spec;
    protected final FluidInteractions interactions = new FluidInteractions();
    private final Supplier<FluidAttributes> type;

    protected ElementalFluid(Spec spec) {

        this.spec = spec;
        this.particleColor = spec.particleColor;
        this.type = FluidAttributes.lazy(this::createAttributes);
        stillFluid = FLUIDS.register(spec.name, () -> new Source(this));
        flowingFluid = FLUIDS.register(flowing(spec.name), () -> new Flowing(this));
        block = BLOCKS.register("fluid_" + spec.name, () -> new ElementalFluidBlock(this, blockProperties()));
        bucket = ITEMS.register(bucket(spec.name), () -> new ElementalBucketItem(this, new Item.Properties()
                .craftRemainder(Items.BUCKET).stacksTo(1).rarity(spec.rarity).tab(TFLegacyItems.TAB)));
    }

    public String name() {

        return spec.name;
    }

    // region SETUP
    protected BlockBehaviour.Properties blockProperties() {

        Material material = new Material.Builder(spec.mapColor).noCollider().notSolidBlocking().nonSolid().destroyOnPush().replaceable().liquid().build();
        return BlockBehaviour.Properties.of(material).noCollission().strength(spec.hardness).lightLevel(state -> spec.light).noLootTable();
    }

    @Override
    protected FlowingFluidCoFH.Properties fluidProperties() {

        // Vanilla flow loses a fixed number of levels (of 8) per block: two gives 1.12's 5- and 6-quanta fluids a
        // spread of three blocks around a source (1.12: four and five).
        return new FlowingFluidCoFH.Properties(type(), stillFluid, flowingFluid).block(block).bucket(bucket)
                .levelDecreasePerBlock(2).tickRate(spec.tickRate).explosionResistance(spec.hardness);
    }

    @Override
    protected Supplier<FluidAttributes> type() {

        return type;
    }

    /** Fills the interaction table; called once every block is registered. */
    public void addInteractions() {

    }

    private FluidAttributes createAttributes() {

        FluidAttributes.Properties properties = FluidAttributes.Properties.create()
                .descriptionId("fluid." + spec.name)
                .lightLevel(spec.light)
                .density(spec.density)
                .viscosity(spec.viscosity)
                .temperature(spec.temperature)
                .rarity(spec.rarity)
                .canSwim(false)
                .canDrown(spec.canDrown)
                .entityPhysics(spec.entityPhysics)
                .canPushEntity(spec.entityPhysics)
                .sound(FluidAttributes.SoundAction.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(FluidAttributes.SoundAction.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
        ElementalFluid fluid = this;
        return new FluidAttributes(properties) {

            @Override
            public void initializeClient(Consumer<IFluidRenderInfo> consumer) {

                consumer.accept(fluid.renderInfo());
            }
        };
    }

    /** Client only. 1.12's TF fluid textures (byte-identical copies ship in modern Thermal's assets). */
    protected IFluidRenderInfo renderInfo() {

        ResourceLocation still = new ResourceLocation("thermal", "block/fluids/" + spec.name + "_still");
        ResourceLocation flow = new ResourceLocation("thermal", "block/fluids/" + spec.name + "_flow");
        ElementalFluid fluid = this;
        return new IFluidRenderInfo() {

            @Override
            public ResourceLocation getStillTexture() {

                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {

                return flow;
            }

            @Nullable
            @Override
            public ResourceLocation getOverlayTexture() {

                return WATER_OVERLAY;
            }

            @Nullable
            @Override
            public ResourceLocation getRenderOverlayTexture(Minecraft mc) {

                return fluid.spec.fogEnd > 0 ? UNDERWATER_LOCATION : null;
            }

            @Override
            public @Nonnull Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {

                // 1.12 BlockFluidCore#getFogColor: the particle colour.
                return fluid.spec.fogEnd > 0 ? fluid.particleColor : fluidFogColor;
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {

                if (fluid.spec.fogEnd <= 0) {
                    return;
                }
                float far = Math.min(fluid.spec.fogEnd, renderDistance);
                RenderSystem.setShaderFogStart(-8F);
                RenderSystem.setShaderFogEnd(far);
                RenderSystem.setShaderFogShape(far < renderDistance ? FogShape.CYLINDER : shape);
            }
        };
    }
    // endregion

    // region BEHAVIOUR
    public LiquidBlock fluidBlock() {

        return block.get();
    }

    public boolean isThis(FluidState state) {

        return !state.isEmpty() && state.getType().isSame(stillFluid.get());
    }

    public boolean isThis(BlockState state) {

        return state.getBlock() == block.get();
    }

    /**
     * Runs at the start of every scheduled tick (1.12 {@code updateTick} before {@code super.updateTick}). Returns
     * true when the fluid moved or vanished and the normal flow must not run.
     */
    protected boolean beforeFlow(Level level, BlockPos pos, FluidState state) {

        return false;
    }

    /** Replaces vanilla flow when it returns true (Aerotheum, which rises). */
    protected boolean flow(Level level, BlockPos pos, FluidState state) {

        return false;
    }

    /** 1.12 {@code onEntityCollidedWithBlock}: every tick, on both sides, for each entity touching the block. */
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

    }

    /** 1.12 {@code getWeakPower}. */
    protected int signal() {

        return 0;
    }

    /** 1.12 {@code checkForInteraction}: the six neighbours and, if {@code corners}, the four horizontal corners. */
    protected void checkForInteraction(Level level, BlockPos pos, boolean corners) {

        if (!isThis(level.getBlockState(pos))) {
            return;
        }
        for (Direction dir : Direction.values()) {
            interactWithBlock(level, pos.relative(dir));
        }
        if (corners) {
            interactWithBlock(level, pos.offset(-1, 0, -1));
            interactWithBlock(level, pos.offset(-1, 0, 1));
            interactWithBlock(level, pos.offset(1, 0, -1));
            interactWithBlock(level, pos.offset(1, 0, 1));
        }
    }

    protected void interactWithBlock(Level level, BlockPos pos) {

    }

    @Nullable
    public BlockState getInteraction(BlockState state) {

        return interactions.get(state);
    }

    /**
     * 1.12 {@code enableSourceFall}: a source block above its own flowing fluid (or, for Pyrotheum, above a flammable
     * block) moves down into it.
     */
    protected boolean sourceFall(Level level, BlockPos pos, FluidState state, boolean intoFlammable) {

        if (!state.isSource()) {
            return false;
        }
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        FluidState belowFluid = belowState.getFluidState();
        if (isThis(belowState) && !belowFluid.isSource() || intoFlammable && Elementals.isFlammable(belowState)) {
            level.setBlock(below, fluidBlock().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return true;
        }
        return false;
    }
    // endregion

    // region FLUID CLASSES
    static boolean blocksSpread(Fluid self, FluidState target) {

        // 1.12 BlockFluidCore#canDisplace: these fluids never displace other fluids.
        return !target.isEmpty() && !target.getType().isSame(self);
    }

    public static class Source extends FlowingFluidCoFH.Source {

        final ElementalFluid owner;

        Source(ElementalFluid owner) {

            super(owner.fluidProperties());
            this.owner = owner;
        }

        @Override
        public void tick(Level level, BlockPos pos, FluidState state) {

            if (owner.beforeFlow(level, pos, state) || owner.flow(level, pos, state)) {
                return;
            }
            super.tick(level, pos, state);
        }

        @Override
        protected boolean canSpreadTo(BlockGetter level, BlockPos fromPos, BlockState fromState, Direction direction, BlockPos toPos, BlockState toState, FluidState toFluid, Fluid fluid) {

            return !blocksSpread(this, toFluid) && super.canSpreadTo(level, fromPos, fromState, direction, toPos, toState, toFluid, fluid);
        }

    }

    public static class Flowing extends FlowingFluidCoFH.Flowing {

        final ElementalFluid owner;

        Flowing(ElementalFluid owner) {

            super(owner.fluidProperties());
            this.owner = owner;
        }

        @Override
        public void tick(Level level, BlockPos pos, FluidState state) {

            if (owner.beforeFlow(level, pos, state) || owner.flow(level, pos, state)) {
                return;
            }
            super.tick(level, pos, state);
        }

        @Override
        protected boolean canSpreadTo(BlockGetter level, BlockPos fromPos, BlockState fromState, Direction direction, BlockPos toPos, BlockState toState, FluidState toFluid, Fluid fluid) {

            return !blocksSpread(this, toFluid) && super.canSpreadTo(level, fromPos, fromState, direction, toPos, toState, toFluid, fluid);
        }

    }

    public static class ElementalFluidBlock extends LiquidBlock {

        final ElementalFluid owner;

        ElementalFluidBlock(ElementalFluid owner, Properties properties) {

            super(owner.stillFluid.get(), properties);
            this.owner = owner;
        }

        public ElementalFluid fluid() {

            return owner;
        }

        @Override
        public String getDescriptionId() {

            return "tile.thermalfoundation.fluid." + owner.name() + ".name";
        }

        @Override
        @SuppressWarnings ("deprecation")
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

            owner.entityInside(state, level, pos, entity);
        }

        @Override
        @SuppressWarnings ("deprecation")
        public boolean isSignalSource(BlockState state) {

            return owner.signal() > 0;
        }

        @Override
        @SuppressWarnings ("deprecation")
        public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {

            return owner.signal();
        }

        /**
         * 1.12 {@code BlockFluidCore#randomDisplayTick}: now and then a drop in the fluid's particle colour falls from
         * under the solid block the fluid rests on (rises above it, for Aerotheum) into open space.
         */
        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {

            int dir = owner.spec.density() < 0 ? 1 : -1;
            double px = pos.getX() + random.nextFloat();
            double py = dir < 0 ? pos.getY() - 1.05D : pos.getY() + 2.10D;
            double pz = pos.getZ() + random.nextFloat();
            BlockPos next = pos.offset(0, dir, 0);
            if (random.nextInt(20) == 0 && level.getBlockState(next).isFaceSturdy(level, next, dir < 0 ? Direction.UP : Direction.DOWN)
                    && !level.getBlockState(pos.offset(0, 2 * dir, 0)).getMaterial().blocksMotion()) {
                level.addParticle(new net.minecraft.core.particles.DustParticleOptions(owner.particleColor, 1.0F), px, py, pz, 0.0D, dir * 0.1D, 0.0D);
            }
        }

    }

    public static class ElementalBucketItem extends BucketItem {

        final ElementalFluid owner;

        ElementalBucketItem(ElementalFluid owner, Properties properties) {

            super(owner.stillFluid.get(), properties);
            this.owner = owner;
        }

        @Override
        public Component getName(ItemStack stack) {

            // 1.12's Forge universal bucket: "%s Bucket" with the fluid's name.
            return Component.translatable("item.thermalfoundation.bucket.name", Component.translatable("fluid." + owner.name()));
        }

    }
    // endregion

}
