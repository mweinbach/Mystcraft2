package cofh.core.mixin.client;

import cofh.lib.api.item.IItemHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Client half of the sneak bypass (Forge: doesSneakBypassUse).
 */
@Mixin (MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    @WrapOperation (method = "performUseItemOn", at = @At (value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSecondaryUseActive()Z"))
    private boolean cofh$sneakBypassUse(LocalPlayer player, Operation<Boolean> original, LocalPlayer p, InteractionHand hand, BlockHitResult hit) {

        return original.call(player) && !(IItemHooks.stackDoesSneakBypassUse(player.getMainHandItem(), player.level, hit.getBlockPos(), player) && IItemHooks.stackDoesSneakBypassUse(player.getOffhandItem(), player.level, hit.getBlockPos(), player));
    }

}
