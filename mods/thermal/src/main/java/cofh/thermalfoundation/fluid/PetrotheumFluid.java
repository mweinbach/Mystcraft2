package cofh.thermalfoundation.fluid;

import com.mojang.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;

/**
 * Tectonic Petrotheum (1.12 {@code BlockFluidPetrotheum}): breaks neighbouring stone, cobblestone and stone bricks
 * down to gravel (with the Extreme option, any stone block is broken and dropped) and gives living, non-undead entities
 * Haste.
 */
public class PetrotheumFluid extends ElementalFluid {

    /** 1.12 {@code Fluid.Petrotheum.Effect}: "If TRUE, Fluid Petrotheum will break apart stone blocks." */
    public static boolean effect = true;
    /** 1.12 {@code Fluid.Petrotheum.Extreme}. */
    public static boolean extreme = false;
    /** 1.12 {@code Fluid.Petrotheum.Fall}. */
    public static boolean enableSourceFall = true;

    public PetrotheumFluid() {

        super(new Spec("petrotheum", 0, 4000, 1500, 350, Rarity.RARE, 6, 10, 1000F, MaterialColor.STONE,
                new Vector3f(0.4F, 0.3F, 0.2F), true, true, 4F));
    }

    @Override
    public void addInteractions() {

        interactions.clear();
        interactions.add(Blocks.STONE, Blocks.GRAVEL);
        interactions.add(Blocks.COBBLESTONE, Blocks.GRAVEL);
        // 1.12 "stonebrick" (any variant): plain, mossy, cracked and chiseled stone bricks.
        interactions.add(Blocks.STONE_BRICKS, Blocks.GRAVEL);
        interactions.add(Blocks.MOSSY_STONE_BRICKS, Blocks.GRAVEL);
        interactions.add(Blocks.CRACKED_STONE_BRICKS, Blocks.GRAVEL);
        interactions.add(Blocks.CHISELED_STONE_BRICKS, Blocks.GRAVEL);
        interactions.add(Blocks.MOSSY_COBBLESTONE, Blocks.GRAVEL);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        if (!effect || level.isClientSide || level.getGameTime() % 8 != 0) {
            return;
        }
        if (entity instanceof LivingEntity living && !Elementals.isUndead(living)) {
            living.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 6 * 20, 0));
        }
    }

    @Override
    protected boolean beforeFlow(Level level, BlockPos pos, FluidState state) {

        if (effect) {
            // 1.12 Petrotheum checks only the six faces, not the corners.
            checkForInteraction(level, pos, false);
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
        if (extreme && state.getMaterial() == Material.STONE && state.getDestroySpeed(level, pos) > 0) {
            level.destroyBlock(pos, true);
            level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.5F, 0.9F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F);
            return;
        }
        BlockState result = getInteraction(state);
        if (result != null) {
            level.setBlock(pos, result, Block.UPDATE_ALL);
        }
    }

}
