package cofh.core.mixin;

import cofh.core.event.CoreCommonEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractMegaTreeGrower;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sapling growth reduction, where Forge fired SaplingGrowTreeEvent.
 */
@Mixin ({AbstractTreeGrower.class, AbstractMegaTreeGrower.class})
public abstract class AbstractTreeGrowerMixin {

    @Inject (method = "growTree", at = @At ("HEAD"), cancellable = true)
    private void cofh$growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random, CallbackInfoReturnable<Boolean> cir) {

        if (!CoreCommonEvents.canGrowTree(random)) {
            cir.setReturnValue(false);
        }
    }

}
