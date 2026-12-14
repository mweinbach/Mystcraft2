package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.CommonEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Remembers the player breaking a block while the block drops its loot and experience (Forge: BlockEvent.BreakEvent's
 * experience, read by {@code BlockMixin}); Reach for the server's block breaking distance check.
 */
@Mixin (ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @WrapOperation (method = "destroyBlock", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;playerDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void ensorcellation$playerDestroy(Block block, Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack stack, Operation<Void> original) {

        Player previous = CommonEvents.BLOCK_BREAKER.get();
        CommonEvents.BLOCK_BREAKER.set(player);
        try {
            original.call(block, level, player, pos, state, blockEntity, stack);
        } finally {
            CommonEvents.BLOCK_BREAKER.set(previous);
        }
    }

    @ModifyExpressionValue (method = "handleBlockBreakAction", require = 0, at = @At (value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double ensorcellation$reach(double distanceSqr) {

        return CommonEvents.extendReachSqr(player, distanceSqr);
    }

}
