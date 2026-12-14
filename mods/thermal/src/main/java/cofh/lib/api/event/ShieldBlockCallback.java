package cofh.lib.api.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port: Forge's {@code ShieldBlockEvent}, fired from {@code LivingEntity#hurt} when an entity's raised shield blocks a hit
 * ({@code cofh.core.mixin.LivingEntityMixin}). Listeners may block only part of the damage, spare the shield from
 * damage, or cancel the block altogether (the whole hit then lands, as if the shield were not raised).
 * <p>
 * CoFH shields ({@link cofh.lib.api.item.IShieldItem}) are asked in the {@link #HIGH} phase, as upstream's HIGH-priority
 * {@code ShieldEvents} listener; listeners in the default phase see their result.
 */
@FunctionalInterface
public interface ShieldBlockCallback {

    ResourceLocation HIGH = new ResourceLocation("cofh_core", "high");

    Event<ShieldBlockCallback> EVENT = EventFactory.createWithPhases(ShieldBlockCallback.class, listeners -> block -> {
        for (ShieldBlockCallback listener : listeners) {
            if (block.isCanceled()) {
                return;
            }
            listener.onShieldBlock(block);
        }
    }, HIGH, Event.DEFAULT_PHASE);

    void onShieldBlock(ShieldBlock block);

    /**
     * Fires the event; vanilla's full block when nobody changes anything.
     */
    static ShieldBlock fire(LivingEntity entity, DamageSource source, float amount) {

        ShieldBlock block = new ShieldBlock(entity, source, amount);
        EVENT.invoker().onShieldBlock(block);
        return block;
    }

    final class ShieldBlock {

        private final LivingEntity entity;
        private final DamageSource source;
        private final float originalBlocked;
        private float blocked;
        private boolean shieldTakesDamage = true;
        private boolean canceled;

        public ShieldBlock(LivingEntity entity, DamageSource source, float amount) {

            this.entity = entity;
            this.source = source;
            this.originalBlocked = amount;
            this.blocked = amount;
        }

        public LivingEntity getEntity() {

            return entity;
        }

        public DamageSource getDamageSource() {

            return source;
        }

        /**
         * The whole damage of the hit, which vanilla blocks.
         */
        public float getOriginalBlockedDamage() {

            return originalBlocked;
        }

        public float getBlockedDamage() {

            return blocked;
        }

        /**
         * How much of the hit the shield takes, between 0 and the original damage.
         */
        public void setBlockedDamage(float blocked) {

            this.blocked = Math.max(0.0F, Math.min(originalBlocked, blocked));
        }

        public boolean shieldTakesDamage() {

            return shieldTakesDamage;
        }

        public void setShieldTakesDamage(boolean shieldTakesDamage) {

            this.shieldTakesDamage = shieldTakesDamage;
        }

        public boolean isCanceled() {

            return canceled;
        }

        public void setCanceled(boolean canceled) {

            this.canceled = canceled;
        }

    }

}
