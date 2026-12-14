package cofh.core.mixin;

import cofh.lib.api.item.IItemHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sneak-using a block still uses the block when both held items allow it (Forge: doesSneakBypassUse).
 */
@Mixin (ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @WrapOperation (method = "useItemOn", at = @At (value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSecondaryUseActive()Z"))
    private boolean cofh$sneakBypassUse(ServerPlayer player, Operation<Boolean> original, ServerPlayer p, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit) {

        return original.call(player) && !(IItemHooks.stackDoesSneakBypassUse(player.getMainHandItem(), level, hit.getBlockPos(), player) && IItemHooks.stackDoesSneakBypassUse(player.getOffhandItem(), level, hit.getBlockPos(), player));
    }

}
