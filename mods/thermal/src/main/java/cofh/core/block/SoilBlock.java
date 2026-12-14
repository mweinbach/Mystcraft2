package cofh.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import cofh.lib.block.PlantType;
import net.fabricmc.fabric.api.registry.TillableBlockRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static cofh.lib.util.Constants.FUNGUS;
import static cofh.lib.block.PlantType.*;

public class SoilBlock extends Block {

    protected static final VoxelShape SHAPE_TILLED = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.0D, 16.0D);

    private static final List<SoilBlock> SOILS = new ArrayList<>();

    protected Supplier<Block> otherBlock = () -> Blocks.DIRT;

    public SoilBlock(Properties properties) {

        super(properties);
        SOILS.add(this);
    }

    /**
     * Lets hoes till untilled soils into their tilled block (Forge: getToolModifiedState with HOE_TILL).
     */
    public static void registerTillables() {

        for (SoilBlock soil : SOILS) {
            if (!soil.isTilled()) {
                TillableBlockRegistry.register(soil, context -> context.getLevel().getBlockState(context.getClickedPos().above()).isAir(), soil.otherBlock.get().defaultBlockState());
            }
        }
    }

    public boolean isTilled() {

        return false;
    }

    public SoilBlock otherBlock(Supplier<Block> dirt) {

        this.otherBlock = dirt;
        return this;
    }

    /**
     * Whether a plant of the given type may grow on this soil; checked from {@code cofh.core.mixin.CropBlockMixin},
     * {@code StemBlockMixin} and {@code BushBlockMixin}.
     */
    public boolean canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction facing, PlantType type) {

        return canSustainPlant(state, world, pos, facing, type, isTilled());
    }

    protected boolean canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction facing, PlantType type, boolean tilled) {

        if (world.getBlockState(pos.relative(facing)).getBlock() instanceof AttachedStemBlock) {
            return true;
        }

        if (type == CROP) {
            return tilled;
        }
        if (type == CAVE || type == DESERT || type == PLAINS || type == FUNGUS) {
            return !tilled;
        }
        if (type == BEACH) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos qPos = pos.relative(direction);
                if (world.getFluidState(qPos).is(FluidTags.WATER) || world.getBlockState(qPos).getBlock() == Blocks.FROSTED_ICE) {
                    return true;
                }
            }
        }
        //        if (plantable instanceof BushBlock && ((BushBlock) plantable).isValidGround(state, world, pos)) {
        //            return true;
        //        }
        return false;
    }

    public boolean isFertile(BlockState state, BlockGetter world, BlockPos pos) {

        return true;
    }

}
