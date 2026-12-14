package cofh.lib.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A vanilla {@link FlowingFluid} whose still/flowing pair, block, bucket and attributes come from {@link Properties}.
 */
public abstract class FlowingFluidCoFH extends FlowingFluid {

    protected final Supplier<FluidAttributes> attributes;
    protected final Supplier<? extends Fluid> still;
    protected final Supplier<? extends Fluid> flowing;
    @Nullable
    protected final Supplier<? extends LiquidBlock> block;
    @Nullable
    protected final Supplier<? extends Item> bucket;
    protected final boolean canConvertToSource;
    protected final int slopeFindDistance;
    protected final int levelDecreasePerBlock;
    protected final int tickRate;
    protected final float explosionResistance;

    protected FlowingFluidCoFH(Properties properties) {

        this.attributes = properties.attributes;
        this.still = properties.still;
        this.flowing = properties.flowing;
        this.block = properties.block;
        this.bucket = properties.bucket;
        this.canConvertToSource = properties.canConvertToSource;
        this.slopeFindDistance = properties.slopeFindDistance;
        this.levelDecreasePerBlock = properties.levelDecreasePerBlock;
        this.tickRate = properties.tickRate;
        this.explosionResistance = properties.explosionResistance;
    }

    public FluidAttributes getAttributes() {

        return attributes.get();
    }

    @Override
    public Fluid getFlowing() {

        return flowing.get();
    }

    @Override
    public Fluid getSource() {

        return still.get();
    }

    @Override
    protected boolean canConvertToSource() {

        return canConvertToSource;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {

        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {

        return slopeFindDistance;
    }

    @Override
    protected int getDropOff(LevelReader level) {

        return levelDecreasePerBlock;
    }

    @Override
    public Item getBucket() {

        return bucket != null ? bucket.get() : Items.AIR;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {

        return direction == Direction.DOWN && !isSame(fluid);
    }

    @Override
    public int getTickDelay(LevelReader level) {

        return tickRate;
    }

    @Override
    protected float getExplosionResistance() {

        return explosionResistance;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {

        if (block == null) {
            return Blocks.AIR.defaultBlockState();
        }
        return block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public boolean isSame(Fluid fluid) {

        return fluid == still.get() || fluid == flowing.get();
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {

        return Optional.ofNullable(getAttributes().getSound(FluidAttributes.SoundAction.BUCKET_FILL));
    }

    public static class Flowing extends FlowingFluidCoFH {

        public Flowing(Properties properties) {

            super(properties);
            registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {

            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {

            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {

            return false;
        }

    }

    public static class Source extends FlowingFluidCoFH {

        public Source(Properties properties) {

            super(properties);
        }

        @Override
        public int getAmount(FluidState state) {

            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {

            return true;
        }

    }

    public static class Properties {

        private final Supplier<FluidAttributes> attributes;
        private final Supplier<? extends Fluid> still;
        private final Supplier<? extends Fluid> flowing;
        private Supplier<? extends LiquidBlock> block;
        private Supplier<? extends Item> bucket;
        private boolean canConvertToSource = false;
        private int slopeFindDistance = 4;
        private int levelDecreasePerBlock = 1;
        private int tickRate = 5;
        private float explosionResistance = 1;

        public Properties(Supplier<FluidAttributes> attributes, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {

            this.attributes = attributes;
            this.still = still;
            this.flowing = flowing;
        }

        public Properties block(Supplier<? extends LiquidBlock> block) {

            this.block = block;
            return this;
        }

        public Properties bucket(Supplier<? extends Item> bucket) {

            this.bucket = bucket;
            return this;
        }

        public Properties canConvertToSource(boolean canConvertToSource) {

            this.canConvertToSource = canConvertToSource;
            return this;
        }

        public Properties slopeFindDistance(int slopeFindDistance) {

            this.slopeFindDistance = slopeFindDistance;
            return this;
        }

        public Properties levelDecreasePerBlock(int levelDecreasePerBlock) {

            this.levelDecreasePerBlock = levelDecreasePerBlock;
            return this;
        }

        public Properties tickRate(int tickRate) {

            this.tickRate = tickRate;
            return this;
        }

        public Properties explosionResistance(float explosionResistance) {

            this.explosionResistance = explosionResistance;
            return this;
        }

    }

}
