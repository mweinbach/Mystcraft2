package cofh.ensorcellation.mixin;

import cofh.ensorcellation.event.CommonEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Reach for the server's block use distance checks (Forge: the REACH_DISTANCE attribute).
 */
@Mixin (ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @ModifyExpressionValue (method = "handleUseItemOn", at = @At (value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double ensorcellation$reachHit(double distanceSqr) {

        return CommonEvents.extendReachSqr(player, distanceSqr);
    }

    @ModifyConstant (method = "handleUseItemOn", constant = @Constant (doubleValue = 64.0D))
    private double ensorcellation$reachUse(double distanceSqr) {

        return CommonEvents.extendReachSqr(player, distanceSqr);
    }

}
