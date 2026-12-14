package moze_intel.projecte.events;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Game hooks ProjectE needs where Fabric API has no callback. ProjectE's mixins fire them at the points Forge fired the
 * matching events; ProjectE's own handlers are the listeners.
 */
public final class PEEvents {

	private PEEvents() {
	}

	/**
	 * Before a living entity takes damage (Forge's {@code LivingAttackEvent}). Returning {@code false} cancels the hit as if it
	 * never happened.
	 */
	public static final Event<LivingAttack> LIVING_ATTACK = EventFactory.createArrayBacked(LivingAttack.class, listeners -> (entity, source, amount) -> {
		for (LivingAttack listener : listeners) {
			if (!listener.allowAttack(entity, source, amount)) {
				return false;
			}
		}
		return true;
	});

	/**
	 * When the damage a living entity takes is applied (Forge's {@code LivingHurtEvent}). Each listener gets the amount the
	 * previous one returned; zero or less cancels the damage.
	 */
	public static final Event<LivingHurt> LIVING_HURT = EventFactory.createArrayBacked(LivingHurt.class, listeners -> (entity, source, amount) -> {
		for (LivingHurt listener : listeners) {
			amount = listener.onHurt(entity, source, amount);
			if (amount <= 0) {
				return amount;
			}
		}
		return amount;
	});

	/**
	 * After a living entity jumps (Forge's {@code LivingJumpEvent}), on both sides.
	 */
	public static final Event<LivingJump> LIVING_JUMP = EventFactory.createArrayBacked(LivingJump.class, listeners -> entity -> {
		for (LivingJump listener : listeners) {
			listener.onJump(entity);
		}
	});

	/**
	 * At the end of a player's tick (Forge's {@code PlayerTickEvent} in phase {@code END}), on both sides.
	 */
	public static final Event<PlayerTick> PLAYER_TICK_END = EventFactory.createArrayBacked(PlayerTick.class, listeners -> player -> {
		for (PlayerTick listener : listeners) {
			listener.onTick(player);
		}
	});

	/**
	 * When a player entity is constructed, before its saved data loads (Forge's {@code EntityConstructing}).
	 */
	public static final Event<PlayerConstructed> PLAYER_CONSTRUCTED = EventFactory.createArrayBacked(PlayerConstructed.class, listeners -> player -> {
		for (PlayerConstructed listener : listeners) {
			listener.onConstructed(player);
		}
	});

	/**
	 * On the server when a player touches an item entity it may pick up (Forge's {@code EntityItemPickupEvent}). A listener
	 * returning {@code true} has handled the pickup and vanilla's is skipped.
	 */
	public static final Event<ItemPickup> ITEM_PICKUP = EventFactory.createArrayBacked(ItemPickup.class, listeners -> (player, item) -> {
		for (ItemPickup listener : listeners) {
			if (listener.onPickup(player, item)) {
				return true;
			}
		}
		return false;
	});

	/**
	 * While the server's data pack reload listeners are collected (Forge's {@code AddReloadListenerEvent}). Listeners added run
	 * after vanilla's.
	 */
	public static final Event<AddReloadListeners> ADD_RELOAD_LISTENERS = EventFactory.createArrayBacked(AddReloadListeners.class, listeners -> (resources, add) -> {
		for (AddReloadListeners listener : listeners) {
			listener.addListeners(resources, add);
		}
	});

	@FunctionalInterface
	public interface LivingAttack {

		boolean allowAttack(LivingEntity entity, DamageSource source, float amount);
	}

	@FunctionalInterface
	public interface LivingHurt {

		float onHurt(LivingEntity entity, DamageSource source, float amount);
	}

	@FunctionalInterface
	public interface LivingJump {

		void onJump(LivingEntity entity);
	}

	@FunctionalInterface
	public interface PlayerTick {

		void onTick(Player player);
	}

	@FunctionalInterface
	public interface PlayerConstructed {

		void onConstructed(Player player);
	}

	@FunctionalInterface
	public interface ItemPickup {

		boolean onPickup(Player player, ItemEntity item);
	}

	@FunctionalInterface
	public interface AddReloadListeners {

		void addListeners(ReloadableServerResources resources, Consumer<PreparableReloadListener> add);
	}
}
