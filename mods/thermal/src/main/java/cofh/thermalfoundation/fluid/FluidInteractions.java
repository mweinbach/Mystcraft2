package cofh.thermalfoundation.fluid;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * CoFH Core 1.12's {@code BlockFluidInteractive} block conversion table: what a neighbouring block becomes when the
 * fluid touches it, either for one exact state or for any state of a block.
 */
public final class FluidInteractions {

    private final Map<BlockState, BlockState> exact = new HashMap<>();
    private final Map<Block, UnaryOperator<BlockState>> anyState = new HashMap<>();

    /** Any state of {@code pre} becomes the default state of {@code post} (1.12 {@code addInteraction(Block, Block)}). */
    public void add(Block pre, Block post) {

        add(pre, post.defaultBlockState());
    }

    public void add(Block pre, BlockState post) {

        anyState.put(pre, state -> post);
    }

    /** Any state of {@code pre} becomes what {@code result} makes of it (used to keep stair facing and halves). */
    public void add(Block pre, UnaryOperator<BlockState> result) {

        anyState.put(pre, result);
    }

    /** Only this exact state converts (1.12 {@code addInteraction(IBlockState, IBlockState)}). */
    public void add(BlockState pre, BlockState post) {

        exact.put(pre, post);
    }

    public void clear() {

        exact.clear();
        anyState.clear();
    }

    @Nullable
    public BlockState get(BlockState state) {

        BlockState result = exact.get(state);
        if (result != null) {
            return result;
        }
        UnaryOperator<BlockState> op = anyState.get(state.getBlock());
        return op == null ? null : op.apply(state);
    }

}
