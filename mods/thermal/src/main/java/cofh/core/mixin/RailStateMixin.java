package cofh.core.mixin;

import cofh.lib.api.block.IRailBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RailState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's {@code canMakeSlopes} rail hook. Rails that refuse slopes (CoFH crossover rails) stay flat when a
 * neighbouring rail would raise them, instead of being given a shape their state cannot hold.
 */
@Mixin (RailState.class)
public abstract class RailStateMixin {

    @Shadow
    @Final
    private Level level;

    @Shadow
    @Final
    private BlockPos pos;

    @WrapOperation (method = {"connectTo", "place"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;setValue(Lnet/minecraft/world/level/block/state/properties/Property;Ljava/lang/Comparable;)Ljava/lang/Object;"))
    private Object cofh$flattenSlopes(BlockState state, Property<?> property, Comparable<?> value, Operation<Object> original) {

        if (value instanceof RailShape shape && shape.isAscending() && state.getBlock() instanceof IRailBlock rail && !rail.canMakeSlopes(state, level, pos)) {
            value = switch (shape) {
                case ASCENDING_EAST, ASCENDING_WEST -> RailShape.EAST_WEST;
                default -> RailShape.NORTH_SOUTH;
            };
        }
        return original.call(state, property, value);
    }

}
