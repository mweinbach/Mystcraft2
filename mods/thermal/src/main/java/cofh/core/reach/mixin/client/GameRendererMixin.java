package cofh.core.reach.mixin.client;

import cofh.core.reach.ReachHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Port: Forge's ATTACK_RANGE in the entity pick (only without Reach Entity Attributes, see {@link ReachHelper}).
 * Vanilla searches entities up to the block pick range and keeps them only within 3 blocks (the 9.0 squared limit); an
 * entity reach bonus lengthens both. Same injection points and kinds as Pehkui's, which chain with these.
 */
@Mixin (GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @ModifyVariable (method = "pick", ordinal = 0, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", shift = At.Shift.BEFORE))
    private double cofh$entitySearchDistance(double distance) {

        double bonus = ReachHelper.getEntityReachBonus(minecraft.player);
        return bonus > 0.0D ? Math.max(distance, ReachHelper.BASE_ENTITY_REACH + bonus) : distance;
    }

    @ModifyVariable (method = "pick", ordinal = 1, at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private double cofh$entitySearchDistanceSqr(double distanceSqr) {

        double bonus = ReachHelper.getEntityReachBonus(minecraft.player);
        if (bonus > 0.0D && (minecraft.hitResult == null || minecraft.hitResult.getType() == HitResult.Type.MISS)) {
            double reach = ReachHelper.BASE_ENTITY_REACH + bonus;
            return Math.max(distanceSqr, reach * reach);
        }
        return distanceSqr;
    }

    @ModifyExpressionValue (method = "pick", at = @At (value = "CONSTANT", args = "doubleValue=9.0D"))
    private double cofh$entityReachSqr(double reachSqr) {

        return ReachHelper.extendEntityReachSqr(minecraft.player, reachSqr);
    }

}
