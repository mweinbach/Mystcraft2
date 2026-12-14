package cofh.lib.api.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

import javax.annotation.Nullable;

/**
 * Port: the rail hooks Forge adds to {@link BaseRailBlock}. Vanilla has no per-rail speed, cart-dependent direction
 * or slope control; {@code cofh.core.mixin.AbstractMinecartMixin} and {@code RailStateMixin} call these for CoFH rails
 * only, so vanilla and other mods' rails behave as before.
 */
public interface IRailBlock {

    /**
     * Top speed of a minecart on this rail, in blocks per tick. Forge's default is 0.4 (vanilla's dry-rail speed).
     */
    default float getRailMaxSpeed(BlockState state, Level world, BlockPos pos, AbstractMinecart cart) {

        return 0.4F;
    }

    /**
     * Shape a passing cart follows. {@code cart} is null when no cart is involved.
     */
    default RailShape getRailDirection(BlockState state, BlockGetter world, BlockPos pos, @Nullable AbstractMinecart cart) {

        return state.getValue(((BaseRailBlock) this).getShapeProperty());
    }

    /**
     * Whether neighbouring rails may turn this rail into a slope.
     */
    default boolean canMakeSlopes(BlockState state, BlockGetter world, BlockPos pos) {

        return true;
    }

}
