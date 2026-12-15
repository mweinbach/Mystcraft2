package cofh.thermalfoundation.fluid;

import com.mojang.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraft.world.phys.Vec3;

/**
 * Zephyrean Aerotheum (1.12 {@code BlockFluidAerotheum}): a lighter-than-air fluid (density -800) that flows upwards
 * and spreads under ceilings, whose source blocks float up through it and dissipate high in the world. Entities are
 * never "in" it (1.12 {@code isEntityInsideMaterial} returned false for negative densities), so it has no fluid
 * physics; touching it slows living entities' horizontal motion and falls and gives Levitation to the living, and sends
 * projectiles astray.
 * <p>
 * Vanilla fluids only flow down, so the flow is this class's own, a mirror image of vanilla's: a block with Aerotheum
 * below it is a rising column, and a block that cannot rise spreads sideways losing two levels per block (no slope
 * search). Spreading blocks render as layers on the floor of their block space.
 */
public class AerotheumFluid extends ElementalFluid {

    /** 1.12 {@code Fluid.Aerotheum.Effect}: "If TRUE, Fluid Aerotheum will slow and redirect entities on contact." */
    public static boolean effect = true;
    /** 1.12 {@code Fluid.Aerotheum.Dissipate}. */
    public static boolean enableSourceDissipate = true;
    /** 1.12 {@code Fluid.Aerotheum.Float}. */
    public static boolean enableSourceFloat = true;
    /** 1.12 {@code Fluid.Aerotheum.MaxHeight}: Aerotheum always dissipates above this y. */
    public static int maxHeight = 120;

    public AerotheumFluid() {

        super(new Spec("aerotheum", 0, -800, 100, 300, Rarity.RARE, 6, 8, 1F, MaterialColor.NONE,
                new Vector3f(0.65F, 0.65F, 0.48F), false, false, 0F));
    }

    // region FLOW
    private boolean shouldSourceBlockDissipate(Level level, BlockPos pos) {

        int y = pos.getY() + 1;
        return enableSourceDissipate && (y > maxHeight || y >= level.getMaxBuildHeight() || y > maxHeight * 0.8F && !canRiseInto(level, pos.above()));
    }

    private boolean shouldSourceBlockFloat(Level level, BlockPos pos) {

        FluidState above = level.getFluidState(pos.above());
        return enableSourceFloat && isThis(above) && !above.isSource();
    }

    /** 1.12 {@code canDisplace} for this fluid: air, its own fluid, or a replaceable block holding no fluid. */
    private boolean canRiseInto(Level level, BlockPos pos) {

        BlockState state = level.getBlockState(pos);
        if (state.isAir() || isThis(state)) {
            return true;
        }
        return state.getMaterial().isReplaceable() && state.getFluidState().isEmpty() && !state.getMaterial().isLiquid();
    }

    private FluidState flowing(int amount, boolean rising) {

        return ((FlowingFluid) flowingFluid.get()).getFlowing(amount, rising);
    }

    /** The state a non-source block should have now: the mirror image of vanilla's {@code getNewLiquid}. */
    private FluidState computeState(Level level, BlockPos pos) {

        if (isThis(level.getFluidState(pos.below()))) {
            return flowing(8, true);
        }
        int max = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            FluidState side = level.getFluidState(pos.relative(dir));
            if (isThis(side)) {
                max = Math.max(max, side.isSource() || side.getValue(FlowingFluid.FALLING) ? 8 : side.getAmount());
            }
        }
        int amount = max - 2;
        return amount <= 0 ? net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState() : flowing(amount, false);
    }

    private void place(Level level, BlockPos pos, FluidState state) {

        BlockState old = level.getBlockState(pos);
        if (!old.isAir() && !isThis(old)) {
            Block.dropResources(old, level, pos, old.hasBlockEntity() ? level.getBlockEntity(pos) : null);
        }
        level.setBlock(pos, state.createLegacyBlock(), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getType(), spec.tickRate());
    }

    @Override
    protected boolean flow(Level level, BlockPos pos, FluidState state) {

        if (state.isSource()) {
            if (shouldSourceBlockDissipate(level, pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                return true;
            }
            if (level.random.nextInt(3) == 0 && shouldSourceBlockFloat(level, pos)) {
                level.setBlock(pos.above(), fluidBlock().defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                return true;
            }
            if (shouldSourceBlockFloat(level, pos)) {
                // Keep trying: 1.12 sources were ticked again by their changing neighbours.
                level.scheduleTick(pos, state.getType(), spec.tickRate());
            }
        } else {
            if (pos.getY() > maxHeight) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                return true;
            }
            FluidState updated = computeState(level, pos);
            if (updated.isEmpty()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                return true;
            }
            if (!updated.equals(state)) {
                state = updated;
                level.setBlock(pos, updated.createLegacyBlock(), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, updated.getType(), spec.tickRate());
                level.updateNeighborsAt(pos, fluidBlock());
            }
        }
        spread(level, pos, state);
        return true;
    }

    private void spread(Level level, BlockPos pos, FluidState state) {

        BlockPos above = pos.above();
        // 1.12 BlockFluidClassic: flow vertically if possible, and only otherwise outwards.
        if (above.getY() <= maxHeight && above.getY() < level.getMaxBuildHeight() && canRiseInto(level, above)) {
            FluidState current = level.getFluidState(above);
            if (!isThis(current) || !current.isSource() && !current.getValue(FlowingFluid.FALLING)) {
                place(level, above, flowing(8, true));
            }
            return;
        }
        int amount = (state.isSource() || state.getValue(FlowingFluid.FALLING) ? 8 : state.getAmount()) - 2;
        if (amount <= 0) {
            return;
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(dir);
            if (side.getY() > maxHeight || !canRiseInto(level, side)) {
                continue;
            }
            FluidState current = level.getFluidState(side);
            if (isThis(current) && (current.isSource() || current.getValue(FlowingFluid.FALLING) || current.getAmount() >= amount)) {
                continue;
            }
            place(level, side, flowing(amount, false));
        }
    }
    // endregion

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        if (!effect) {
            return;
        }
        Vec3 m = entity.getDeltaMovement();
        if (entity instanceof LivingEntity) {
            double x = m.x > 0.1 ? 0.1 : m.x;
            double z = m.z > 0.1 ? 0.1 : m.z;
            double y = m.y;
            if (y < -0.2) {
                y *= 0.5;
                entity.fallDistance = entity.fallDistance > 20 ? 20 : entity.fallDistance * 0.5F;
            }
            entity.setDeltaMovement(x, y, z);
        } else if (entity instanceof Projectile) {
            entity.setDeltaMovement(m.x * level.random.nextGaussian() * 1.5, m.y, m.z * level.random.nextGaussian() * 1.5);
        }
        if (level.isClientSide) {
            return;
        }
        if (level.getGameTime() % 8 == 0 && entity instanceof LivingEntity living && !Elementals.isUndead(living)) {
            living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 6 * 20, 0));
        }
    }

    /** True if {@code state} is a rising Aerotheum column block (for tests). */
    public boolean isRising(BlockState state) {

        return isThis(state) && state.getValue(LiquidBlock.LEVEL) >= 8;
    }

}
