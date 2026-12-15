package cofh.thermalfoundation.fluid;

import cofh.thermal.core.entity.monster.Blizz;
import com.mojang.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MaterialColor;

/**
 * Gelid Cryotheum (1.12 {@code BlockFluidCryotheum}): freezes neighbouring water (sources to ice, flowing water to
 * snow) and lava (sources to obsidian, flowing lava to stone), withers leaves and grass, puts out fire, snows on top
 * of solid blocks, and slows, extinguishes and hurts entities; zombies and creepers become snow golems, Blizzes and
 * snow golems are healed and hastened, Blazes take heavy damage.
 */
public class CryotheumFluid extends ElementalFluid {

    /** 1.12 {@code Fluid.Cryotheum.Effect}: "If TRUE, Fluid Cryotheum will be worse than lava, except cold." */
    public static boolean effect = true;
    /** 1.12 {@code Fluid.Cryotheum.Fall}. */
    public static boolean enableSourceFall = true;

    public CryotheumFluid() {

        super(new Spec("cryotheum", 0, 4000, 4000, 50, Rarity.RARE, 5, 15, 1000F, MaterialColor.ICE,
                new Vector3f(0.15F, 0.7F, 1.0F), true, true, 6F));
    }

    @Override
    public void addInteractions() {

        interactions.clear();
        interactions.add(Blocks.GRASS_BLOCK, Blocks.DIRT);
        // Exact source states first, then any (flowing) state of the block.
        interactions.add(Blocks.WATER.defaultBlockState(), Blocks.ICE.defaultBlockState());
        interactions.add(Blocks.WATER, Blocks.SNOW_BLOCK);
        interactions.add(Blocks.LAVA.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState());
        interactions.add(Blocks.LAVA, Blocks.STONE);
        // 1.12 "leaves"/"leaves2": every #minecraft:leaves block, checked in interactWithBlock (tags bind later).
        // 1.12 "tallgrass" covered grass, ferns and the dead shrub variant.
        interactions.add(Blocks.GRASS, Blocks.AIR);
        interactions.add(Blocks.FERN, Blocks.AIR);
        interactions.add(Blocks.FIRE, Blocks.AIR);
        interactions.add(Blocks.SOUL_FIRE, Blocks.AIR);
        // 1.12 also froze Energized Glowstone into glowstone; modern Thermal's glowstone fluid has no block.
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        entity.clearFire();
        if (!effect) {
            return;
        }
        Elementals.damp(entity);
        if (level.isClientSide || level.getGameTime() % 8 != 0) {
            return;
        }
        if (entity instanceof Zombie || entity instanceof Creeper) {
            SnowGolem snowman = EntityType.SNOW_GOLEM.create(level);
            if (snowman != null) {
                snowman.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
                level.addFreshEntity(snowman);
            }
            entity.discard();
        } else if (entity instanceof Blizz || entity instanceof SnowGolem) {
            ((LivingEntity) entity).addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 6 * 20, 0));
            ((LivingEntity) entity).addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6 * 20, 0));
        } else if (entity instanceof Blaze) {
            entity.hurt(Elementals.CRYOTHEUM, 10.0F);
        } else {
            Elementals.hurtQuietly(entity, Elementals.CRYOTHEUM, 2.0F);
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
        return enableSourceFall && sourceFall(level, pos, state, false);
    }

    @Override
    protected void interactWithBlock(Level level, BlockPos pos) {

        BlockState state = level.getBlockState(pos);
        if (state.isAir() || isThis(state)) {
            return;
        }
        BlockState result = getInteraction(state);
        if (result == null && state.is(BlockTags.LEAVES)) {
            result = Blocks.AIR.defaultBlockState();
        }
        if (result != null) {
            level.setBlock(pos, result, Block.UPDATE_ALL);
        } else if (state.isFaceSturdy(level, pos, Direction.UP) && level.isEmptyBlock(pos.above())) {
            level.setBlock(pos.above(), Blocks.SNOW.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

}
