package cofh.thermal.core.mixin;

import cofh.thermaldynamics.block.TileGridHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's {@code IForgeBlock#onNeighborChange}: Forge patched {@code Level#updateNeighbourForOutputSignal} (which a
 * block entity calls from {@code setChanged}) to tell every neighbour that a neighbouring block entity changed. Thermal
 * Dynamics 1.12 ducts used it ({@code TileGrid#onNeighborTileChange}) to refresh their cached inventories and tanks.
 * Here the same call only reaches Thermal Dynamics ducts, after vanilla's comparator updates.
 */
@Mixin (Level.class)
public abstract class LevelNeighbourTileMixin {

    @Inject (method = "updateNeighbourForOutputSignal", at = @At ("TAIL"))
    private void thermaldynamics$notifyDucts(BlockPos pos, Block block, CallbackInfo ci) {

        TileGridHooks.onNeighbourBlockEntityChanged((Level) (Object) this, pos);
    }

}
