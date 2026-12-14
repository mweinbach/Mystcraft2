package cofh.core.mixin;

import cofh.core.block.SoilBlock;
import cofh.lib.block.PlantType;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets melon and pumpkin stems grow on tilled CoFH soils.
 */
@Mixin (StemBlock.class)
public abstract class StemBlockMixin {

    @ModifyReturnValue (method = "mayPlaceOn", at = @At ("RETURN"))
    private boolean cofh$soilSustainsStem(boolean original, BlockState state, BlockGetter level, BlockPos pos) {

        return original || state.getBlock() instanceof SoilBlock soil && soil.canSustainPlant(state, level, pos, Direction.UP, PlantType.CROP);
    }

}
