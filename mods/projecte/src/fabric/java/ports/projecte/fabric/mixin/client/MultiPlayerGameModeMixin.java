/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import moze_intel.projecte.gameObjs.blocks.IPlayerRemovalHook;
import moze_intel.projecte.gameObjs.items.IBlockBreakHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The client predicts the same break hooks the server applies. Left-click events stay unwired.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    @Shadow
    private Minecraft minecraft;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void projecte$startBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Player player = this.minecraft.player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof IBlockBreakHook hook && hook.interceptBlockBreak(stack, pos, player)) {
            cir.setReturnValue(false);
        }
    }

    /** As on the server ({@code ServerPlayerGameModeMixin}): only ProjectE's blocks go through {@code onDestroyedByPlayer}. */
    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)V"))
    private void projecte$willDestroyFromHook(Block block, Level level, BlockPos pos, BlockState state, Player player, Operation<Void> original) {
        if (!(block instanceof IPlayerRemovalHook)) {
            original.call(block, level, pos, state, player);
        }
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean projecte$destroyed(Level level, BlockPos pos, BlockState fluidState, int flags, Operation<Boolean> original) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IPlayerRemovalHook hook)) {
            return original.call(level, pos, fluidState, flags);
        }
        return hook.removedByPlayer(state, level, pos, this.minecraft.player, false, level.getFluidState(pos));
    }
}
