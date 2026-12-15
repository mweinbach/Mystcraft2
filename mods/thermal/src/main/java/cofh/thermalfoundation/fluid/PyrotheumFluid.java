package cofh.thermalfoundation.fluid;

import com.mojang.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MaterialColor;

/**
 * Blazing Pyrotheum (1.12 {@code BlockFluidPyrotheum}): sets things alight, bakes neighbouring blocks (cobblestone to
 * stone, sand to glass, water to stone...), hurts and slows entities that touch it and makes creepers explode.
 */
public class PyrotheumFluid extends ElementalFluid {

    /** 1.12 {@code Fluid.Pyrotheum.Effect}: "If TRUE, Fluid Pyrotheum will be worse than lava." */
    public static boolean effect = true;
    /** 1.12 {@code Fluid.Pyrotheum.Fall}. */
    public static boolean enableSourceFall = true;

    public PyrotheumFluid() {

        super(new Spec("pyrotheum", 15, 2000, 1200, 4000, Rarity.RARE, 5, 10, 1000F, MaterialColor.FIRE,
                new Vector3f(1.0F, 0.7F, 0.15F), false, true, 3F));
    }

    @Override
    public void addInteractions() {

        interactions.clear();
        interactions.add(Blocks.COBBLESTONE, Blocks.STONE);
        interactions.add(Blocks.GRASS_BLOCK, Blocks.DIRT);
        interactions.add(Blocks.SAND, Blocks.GLASS);
        interactions.add(Blocks.WATER, Blocks.STONE);
        interactions.add(Blocks.CLAY, Blocks.TERRACOTTA);
        interactions.add(Blocks.ICE, Blocks.STONE);
        interactions.add(Blocks.SNOW_BLOCK, Blocks.AIR);
        interactions.add(Blocks.SNOW, Blocks.AIR);
        // 1.12 "stone_stairs" were cobblestone stairs; they become stone brick stairs facing the same way.
        interactions.add(Blocks.COBBLESTONE_STAIRS, state -> copyProperties(state, Blocks.STONE_BRICK_STAIRS.defaultBlockState()));
    }

    static BlockState copyProperties(BlockState from, BlockState to) {

        for (Property<?> property : from.getProperties()) {
            if (to.hasProperty(property)) {
                to = copy(from, to, property);
            }
        }
        return to;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {

        return to.setValue(property, from.getValue(property));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        if (!effect || entity.fireImmune()) {
            return;
        }
        Elementals.damp(entity);
        if (level.isClientSide) {
            return;
        }
        if (entity instanceof Creeper) {
            level.explode(entity, entity.getX(), entity.getY(), entity.getZ(), 6.0F,
                    level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) ? Explosion.BlockInteraction.BREAK : Explosion.BlockInteraction.NONE);
            entity.discard();
        } else {
            Elementals.hurtQuietly(entity, Elementals.PYROTHEUM, 2.0F);
        }
    }

    @Override
    protected boolean beforeFlow(Level level, BlockPos pos, FluidState state) {

        if (effect) {
            checkForInteraction(level, pos, true);
            if (!isThis(level.getBlockState(pos))) {
                return true;
            }
        }
        return enableSourceFall && sourceFall(level, pos, state, true);
    }

    @Override
    protected void interactWithBlock(Level level, BlockPos pos) {

        BlockState state = level.getBlockState(pos);
        if (state.isAir() || isThis(state)) {
            return;
        }
        BlockState result = getInteraction(state);
        if (result != null) {
            level.setBlock(pos, result, Block.UPDATE_ALL);
            triggerInteractionEffects(level, pos);
        } else if (Elementals.isFlammable(state)) {
            level.setBlock(pos, BaseFireBlock.getState(level, pos), Block.UPDATE_ALL);
        } else if (state.isFaceSturdy(level, pos, Direction.UP) && level.isEmptyBlock(pos.above())) {
            level.setBlock(pos.above(), BaseFireBlock.getState(level, pos.above()), Block.UPDATE_ALL);
        }
    }

    protected void triggerInteractionEffects(Level level, BlockPos pos) {

        if (level.random.nextInt(16) == 0) {
            level.playSound(null, pos, SoundEvents.GENERIC_BURN, SoundSource.BLOCKS, 0.5F, 2.2F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
        }
    }

}
