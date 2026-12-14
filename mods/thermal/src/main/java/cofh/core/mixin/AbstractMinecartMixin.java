package cofh.core.mixin;

import cofh.lib.api.block.IRailBlock;
import cofh.lib.block.PoweredRailBlockCoFH;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's minecart rail hooks, for CoFH rails ({@link IRailBlock}) only. Carts follow
 * {@link IRailBlock#getRailDirection} (crossover rails), take the rail's top speed (capped at Forge's 1.2) and treat
 * CoFH powered and activator rails like the vanilla ones.
 */
@Mixin (AbstractMinecart.class)
public abstract class AbstractMinecartMixin {

    @WrapOperation (method = {"moveAlongTrack", "getPos", "getPosOffs"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;"))
    private Comparable<?> cofh$railDirection(BlockState state, Property<?> property, Operation<Comparable<?>> original) {

        if (state.getBlock() instanceof IRailBlock rail && state.getBlock() instanceof BaseRailBlock base && property == base.getShapeProperty()) {
            AbstractMinecart self = (AbstractMinecart) (Object) this;
            return rail.getRailDirection(state, self.level, self.blockPosition(), self);
        }
        return original.call(state, property);
    }

    @ModifyExpressionValue (method = "moveAlongTrack", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;getMaxSpeed()D"))
    private double cofh$railMaxSpeed(double original, @Local (argsOnly = true) BlockPos pos, @Local (argsOnly = true) BlockState state) {

        if (state.getBlock() instanceof IRailBlock rail) {
            AbstractMinecart self = (AbstractMinecart) (Object) this;
            return Math.min(rail.getRailMaxSpeed(state, self.level, pos, self), 1.2F);
        }
        return original;
    }

    @WrapOperation (method = {"tick", "moveAlongTrack"}, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean cofh$poweredRails(BlockState state, Block block, Operation<Boolean> original) {

        if (state.getBlock() instanceof PoweredRailBlockCoFH rail) {
            if (block == Blocks.POWERED_RAIL) {
                return !rail.isActivatorRail();
            }
            if (block == Blocks.ACTIVATOR_RAIL) {
                return rail.isActivatorRail();
            }
        }
        return original.call(state, block);
    }

}
