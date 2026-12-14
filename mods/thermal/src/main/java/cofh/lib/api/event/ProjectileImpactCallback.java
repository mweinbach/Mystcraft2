package cofh.lib.api.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;

/**
 * Port: Forge's {@code ProjectileImpactEvent} ({@code ForgeEventFactory.onProjectileImpact}). Fired before a projectile
 * acts on what it hit; a listener returning {@code true} cancels the impact, and the projectile flies on.
 * <p>
 * Fired where the CoFH add-ons fired Forge's event (Archer's Paradox's Phantasmal, Prismarine and Frost Arrows,
 * Redstone Arsenal's Flux Slash and Flux Wrench), and where Forge fired it in vanilla's projectile ticks
 * ({@code AbstractArrow}, {@code ThrowableProjectile}, {@code AbstractHurtingProjectile}; {@code cofh.core.mixin}),
 * which covers the other add-on and Thermal projectiles.
 */
@FunctionalInterface
public interface ProjectileImpactCallback {

    Event<ProjectileImpactCallback> EVENT = EventFactory.createArrayBacked(ProjectileImpactCallback.class, listeners -> (projectile, hit) -> {
        for (ProjectileImpactCallback listener : listeners) {
            if (listener.onImpact(projectile, hit)) {
                return true;
            }
        }
        return false;
    });

    /**
     * @return {@code true} to cancel the impact.
     */
    boolean onImpact(Projectile projectile, HitResult hit);

    /**
     * Whether a listener cancels this impact. {@code MISS} results are never posted, as on Forge.
     */
    static boolean isCanceled(Projectile projectile, HitResult hit) {

        return hit != null && hit.getType() != HitResult.Type.MISS && EVENT.invoker().onImpact(projectile, hit);
    }

}
