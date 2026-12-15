package cofh.thermalfoundation.fluid;

import cofh.lib.util.Utils;
import com.mojang.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MaterialColor;

/**
 * Primal Mana (1.12 {@code BlockFluidMana}): transmutes neighbouring blocks (dirt to grass, coarse dirt to podzol,
 * glass to sand, redstone ore lit, lapis ore to lapis blocks, farmland to mycelium, lead ore and blocks to gold, and
 * the transmutations 1.12 left commented out), otherwise leaves snow or fire on top of solid blocks, emits a full
 * redstone signal and now and then teleports entities touching it.
 */
public class ManaFluid extends ElementalFluid {

    /** 1.12 {@code Fluid.Mana.Effect}: "If TRUE, Fluid Mana will do...things." */
    public static boolean effect = true;
    /** 1.12 {@code Fluid.Mana.Fall}. 1.12 read the option but always let Mana sources fall. */
    public static boolean enableSourceFall = true;

    public ManaFluid() {

        super(new Spec("mana", 15, 600, 6000, 350, Rarity.EPIC, 6, 10, 2000F, MaterialColor.COLOR_PURPLE,
                new Vector3f(0.2F, 0.0F, 0.4F), true, true, 4F));
    }

    @Override
    public void addInteractions() {

        interactions.clear();
        interactions.add(Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState());
        interactions.add(Blocks.COARSE_DIRT.defaultBlockState(), Blocks.PODZOL.defaultBlockState());
        interactions.add(Blocks.GLASS, Blocks.SAND);
        interactions.add(Blocks.REDSTONE_ORE, Blocks.REDSTONE_ORE.defaultBlockState().setValue(RedStoneOreBlock.LIT, true));
        interactions.add(Blocks.LAPIS_ORE, Blocks.LAPIS_BLOCK);
        interactions.add(Blocks.FARMLAND, Blocks.MYCELIUM);
        // 1.19's deepslate ores transmute like their stone counterparts.
        interactions.add(Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState().setValue(RedStoneOreBlock.LIT, true));
        interactions.add(Blocks.DEEPSLATE_LAPIS_ORE, Blocks.LAPIS_BLOCK);
        // Thermal Foundation's lead turns to gold. 1.12's silver to mithril (Mana Infused Metal) has no 1.19 target.
        addIfPresent("thermal:lead_ore", Blocks.GOLD_ORE);
        addIfPresent("thermal:deepslate_lead_ore", Blocks.DEEPSLATE_GOLD_ORE);
        addIfPresent("thermal:lead_block", Blocks.GOLD_BLOCK);
        // Finished by the port: the transmutations 1.12 kept commented out ("Fluid Mana will do...things"), with
        // their 1.19 blocks. Diamond ore became Thermal Foundation ore meta 1 (tin); the double stone slabs became
        // their seamless (smooth) variants.
        for (Block glass : new Block[]{Blocks.WHITE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS,
                Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.PINK_STAINED_GLASS,
                Blocks.GRAY_STAINED_GLASS, Blocks.LIGHT_GRAY_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS,
                Blocks.BLUE_STAINED_GLASS, Blocks.BROWN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.RED_STAINED_GLASS,
                Blocks.BLACK_STAINED_GLASS}) {
            interactions.add(glass, Blocks.GLASS);
        }
        addIfPresent(Blocks.DIAMOND_ORE, "thermal:tin_ore");
        addIfPresent(Blocks.DEEPSLATE_DIAMOND_ORE, "thermal:deepslate_tin_ore");
        interactions.add(Blocks.CAULDRON, Blocks.ORANGE_CARPET);
        interactions.add(Blocks.CACTUS, Blocks.CAKE.defaultBlockState().setValue(CakeBlock.BITES, 5));
        interactions.add(Blocks.ENCHANTING_TABLE, Blocks.BREWING_STAND);
        interactions.add(Blocks.BOOKSHELF, Blocks.CHEST);
        Block ender = Registry.BLOCK.get(new ResourceLocation("thermal", "ender_fluid"));
        if (ender != Blocks.AIR) {
            interactions.add(Blocks.ENDER_CHEST, ender);
        }
        interactions.add(Blocks.DRAGON_EGG, Blocks.BEDROCK);
        interactions.add(Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), Blocks.SMOOTH_STONE.defaultBlockState());
        interactions.add(Blocks.SANDSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        interactions.add(Blocks.QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), Blocks.SMOOTH_QUARTZ.defaultBlockState());
    }

    private void addIfPresent(Block pre, String id) {

        Block block = Registry.BLOCK.get(new ResourceLocation(id));
        if (block != Blocks.AIR) {
            interactions.add(pre, block);
        }
    }

    private void addIfPresent(String id, Block result) {

        Block block = Registry.BLOCK.get(new ResourceLocation(id));
        if (block != Blocks.AIR) {
            interactions.add(block, result);
        }
    }

    @Override
    protected int signal() {

        return effect ? 15 : 0;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {

        if (!effect || level.isClientSide || level.getGameTime() % 4 != 0) {
            return;
        }
        if (level.random.nextInt(100) != 0) {
            return;
        }
        // 1.12 adds 8 + [0, 16] on both horizontal axes (Resonant Ender uses -8 + [0, 16]).
        BlockPos randPos = pos.offset(8 + level.random.nextInt(17), level.random.nextInt(8), 8 + level.random.nextInt(17));
        if (!level.getBlockState(randPos).getMaterial().isSolid()) {
            if (entity instanceof LivingEntity) {
                Utils.teleportEntityTo(entity, randPos);
            } else {
                entity.setPos(pos.getX(), pos.getY(), pos.getZ());
                entity.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
            }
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
        if (result != null) {
            level.setBlock(pos, result, Block.UPDATE_ALL);
            triggerInteractionEffects(level, pos);
        } else if (state.isFaceSturdy(level, pos, Direction.UP) && level.isEmptyBlock(pos.above())) {
            if (level.random.nextInt(2) == 0) {
                level.setBlock(pos.above(), Blocks.SNOW.defaultBlockState(), Block.UPDATE_ALL);
            } else {
                level.setBlock(pos.above(), BaseFireBlock.getState(level, pos.above()), Block.UPDATE_ALL);
            }
        }
    }

    protected void triggerInteractionEffects(Level level, BlockPos pos) {

        if (level.random.nextInt(10) == 0) {
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5F, 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
        }
    }

}
