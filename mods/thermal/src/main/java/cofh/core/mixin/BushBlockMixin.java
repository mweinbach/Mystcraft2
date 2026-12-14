package cofh.core.mixin;

import cofh.core.block.SoilBlock;
import cofh.lib.block.PlantType;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets flowers, saplings and other plains plants grow on untilled CoFH soils.
 */
@Mixin (BushBlock.class)
public abstract class BushBlockMixin {

    @ModifyReturnValue (method = "mayPlaceOn", at = @At ("RETURN"))
    private boolean cofh$soilSustainsPlant(boolean original, BlockState state, BlockGetter level, BlockPos pos) {

        return original || state.getBlock() instanceof SoilBlock soil && soil.canSustainPlant(state, level, pos, Direction.UP, PlantType.PLAINS);
    }

}
