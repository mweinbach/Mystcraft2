package cofh.core.mixin;

import cofh.lib.api.event.ProjectileImpactCallback;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: where Forge fired {@code ProjectileImpactEvent} in {@code AbstractHurtingProjectile#tick}: CoFH's {@link ProjectileImpactCallback}.
 * A cancelled impact skips {@code onHit}.
 */
@Mixin (AbstractHurtingProjectile.class)
public abstract class HurtingProjectileImpactMixin {

    @WrapOperation (method = "tick", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractHurtingProjectile;onHit(Lnet/minecraft/world/phys/HitResult;)V"))
    private void cofh$projectileImpact(AbstractHurtingProjectile projectile, HitResult hit, Operation<Void> original) {

        if (!ProjectileImpactCallback.isCanceled(projectile, hit)) {
            original.call(projectile, hit);
        }
    }

}
