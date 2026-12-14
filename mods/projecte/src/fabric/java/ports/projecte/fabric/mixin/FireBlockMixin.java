/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import moze_intel.projecte.gameObjs.blocks.ProjectETNT;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's fire spread calls {@code onCaughtFire} on the block that burned. Vanilla only special-cases {@link TntBlock}
 * and would spawn ordinary primed TNT for ProjectE's explosives, so they prime through {@link ProjectETNT#catchFire}. Their
 * burn odds come from Fabric's flammable block registry ({@code FabricMod}).
 */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {

    @WrapOperation(method = "checkBurnOut", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/block/TntBlock;explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void projecte$primeBurnedTnt(Level level, BlockPos pos, Operation<Void> original, @Local BlockState state) {
        if (state.getBlock() instanceof ProjectETNT tnt) {
            tnt.catchFire(state, level, pos, null, null);
        } else {
            original.call(level, pos);
        }
    }
}
