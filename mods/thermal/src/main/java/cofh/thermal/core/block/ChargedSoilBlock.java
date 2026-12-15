package cofh.thermal.core.block;

import cofh.core.block.SoilBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import cofh.lib.block.PlantType;

public class ChargedSoilBlock extends SoilBlock {

    public static final IntegerProperty CHARGED = IntegerProperty.create("charged", 0, 4);

    /**
     * Growth ticks given to the plant above per soil tick before charge (1 for Phyto-Soil). Port: Rich Phyto-Soil, the
     * next tier (finished from Thermal Cultivation 1.12's unimplemented "rich" soil), gives 2.
     */
    protected int baseBoost = 1;

    public ChargedSoilBlock(Properties properties) {

        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CHARGED, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {

        super.createBlockStateDefinition(builder);
        builder.add(CHARGED);
    }

    @Override
    public void tick(BlockState state, ServerLevel worldIn, BlockPos pos, RandomSource rand) {

        BlockPos abovePos = pos.above();
        BlockState aboveState = worldIn.getBlockState(abovePos);

        if (PlantType.isPlant(aboveState.getBlock()) && aboveState.isRandomlyTicking()) {
            int charge = state.getValue(CHARGED);
            int boost = baseBoost + charge;
            for (int i = 0; i < boost; ++i) {
                aboveState.randomTick(worldIn, abovePos, rand);
            }
            // Port: charge drains as on Phyto-Soil at the same charge, whatever the base boost.
            if (rand.nextInt(1 + charge) > 0) {
                worldIn.setBlock(pos, state.setValue(CHARGED, Math.max(0, charge - 1)), 2);
            }
        }
    }

    public ChargedSoilBlock baseBoost(int baseBoost) {

        this.baseBoost = baseBoost;
        return this;
    }

    public int getBaseBoost() {

        return baseBoost;
    }

    public static void charge(BlockState state, Level worldIn, BlockPos pos) {

        int charge = state.getValue(CHARGED);
        if (charge < 4) {
            worldIn.setBlock(pos, state.setValue(CHARGED, charge + 1), 2);
        } else if (worldIn instanceof ServerLevel) {
            state.getBlock().tick(state, (ServerLevel) worldIn, pos, worldIn.random);
        }
    }

}
