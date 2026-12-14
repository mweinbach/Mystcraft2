package cofh.core.reach.mixin;

import cofh.core.reach.ReachHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: Forge's REACH_DISTANCE in the server's block breaking distance check (only without Reach Entity Attributes,
 * see {@link ReachHelper}).
 */
@Mixin (ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @ModifyExpressionValue (method = "handleBlockBreakAction", at = @At (value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double cofh$blockReach(double distanceSqr) {

        return ReachHelper.extendBlockReachSqr(player, distanceSqr);
    }

}
