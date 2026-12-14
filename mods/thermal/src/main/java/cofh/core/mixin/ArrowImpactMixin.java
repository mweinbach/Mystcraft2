package cofh.core.mixin;

import cofh.lib.api.event.ProjectileImpactCallback;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Port: where Forge fired {@code ProjectileImpactEvent} in {@code AbstractArrow#tick}: CoFH's {@link ProjectileImpactCallback}.
 * A cancelled impact skips {@code onHit}.
 */
@Mixin (AbstractArrow.class)
public abstract class ArrowImpactMixin {

    @WrapOperation (method = "tick", at = @At (value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;onHit(Lnet/minecraft/world/phys/HitResult;)V"))
    private void cofh$projectileImpact(AbstractArrow projectile, HitResult hit, Operation<Void> original) {

        if (!ProjectileImpactCallback.isCanceled(projectile, hit)) {
            original.call(projectile, hit);
        }
    }

}
