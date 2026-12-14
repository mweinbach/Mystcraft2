package cofh.lib.api.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.Collection;

/**
 * Port: Forge's {@code LivingDropsEvent}. Fired at the end of {@code LivingEntity#dropAllDeathLoot} with the item entities
 * the death dropped (loot table, custom death loot and equipment, everything that went through
 * {@code Entity#spawnAtLocation}), before they are added to the level. Listeners may add, change or remove drops, or
 * return {@code true} to drop nothing. Ensorcellation adds Hunter's Bounty, Outlaw and Vorpal drops here, as upstream.
 * <p>
 * With Porting Lib installed the collection is Porting Lib's own capture list (it fires its {@code LivingEntityLootEvents}
 * afterwards over the same list), so both mods' listeners edit the same drops. A player's inventory, dropped by
 * {@code Inventory#dropAll}, is not in the list.
 */
@FunctionalInterface
public interface LivingDropsCallback {

    /**
     * Phase for listeners that add drops before the default phase sees the list (upstream's HIGH priority listeners,
     * such as Ensorcellation's).
     */
    ResourceLocation HIGH = new ResourceLocation("cofh_core", "high");

    Event<LivingDropsCallback> EVENT = EventFactory.createWithPhases(LivingDropsCallback.class, listeners -> (entity, source, drops, lootingLevel, recentlyHit) -> {
        for (LivingDropsCallback listener : listeners) {
            if (listener.onLivingDrops(entity, source, drops, lootingLevel, recentlyHit)) {
                return true;
            }
        }
        return false;
    }, HIGH, Event.DEFAULT_PHASE);

    /**
     * @return {@code true} to cancel: none of the drops are added to the level.
     */
    boolean onLivingDrops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, int lootingLevel, boolean recentlyHit);

}
