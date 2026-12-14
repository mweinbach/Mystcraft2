package cofh.core.mixin;

import cofh.core.block.SoilBlock;
import cofh.lib.block.CropBlockCoFH;
import cofh.lib.block.PlantType;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets crops grow on CoFH soils and treats fertile CoFH soil like moist farmland for growth speed
 * (Forge: canSustainPlant and isFertile).
 */
@Mixin (CropBlock.class)
public abstract class CropBlockMixin {

    @ModifyReturnValue (method = "mayPlaceOn", at = @At ("RETURN"))
    private boolean cofh$soilSustainsCrop(boolean original, BlockState state, BlockGetter level, BlockPos pos) {

        if (original || !(state.getBlock() instanceof SoilBlock soil)) {
            return original;
        }
        PlantType type = (Object) this instanceof CropBlockCoFH crop ? crop.getPlantType(level, pos.above()) : PlantType.CROP;
        return soil.canSustainPlant(state, level, pos, Direction.UP, type);
    }

    @ModifyReturnValue (method = "getGrowthSpeed", at = @At ("RETURN"))
    private static float cofh$fertileSoil(float speed, Block block, BlockGetter level, BlockPos pos) {

        BlockPos below = pos.below();
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                BlockPos soilPos = below.offset(dx, 0, dz);
                BlockState soilState = level.getBlockState(soilPos);
                if (soilState.getBlock() instanceof SoilBlock soil && soil.canSustainPlant(soilState, level, soilPos, Direction.UP, PlantType.CROP) && soil.isFertile(soilState, level, soilPos)) {
                    speed += (dx == 0 && dz == 0) ? 3.0F : 0.75F;
                }
            }
        }
        return speed;
    }

}
