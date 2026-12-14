package cofh.core.reach.mixin;

import cofh.core.reach.ReachHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's REACH_DISTANCE and ATTACK_RANGE in the server's use and interaction distance checks (only without Reach
 * Entity Attributes, see {@link ReachHelper}). {@code @ModifyExpressionValue} chains with Pehkui's injectors on the
 * same field reads and constant.
 */
@Mixin (ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @ModifyExpressionValue (method = "handleUseItemOn", at = @At (value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double cofh$blockReachHit(double distanceSqr) {

        return ReachHelper.extendBlockReachSqr(player, distanceSqr);
    }

    @ModifyExpressionValue (method = "handleUseItemOn", at = @At (value = "CONSTANT", args = "doubleValue=64.0D"))
    private double cofh$blockReachUse(double distanceSqr) {

        return ReachHelper.extendBlockReachSqr(player, distanceSqr);
    }

    @ModifyExpressionValue (method = "handleInteract", at = @At (value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double cofh$entityReach(double distanceSqr) {

        return ReachHelper.extendEntityReachSqr(player, distanceSqr);
    }

}
