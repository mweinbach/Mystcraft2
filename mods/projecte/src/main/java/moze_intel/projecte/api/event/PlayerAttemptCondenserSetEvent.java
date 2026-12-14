package moze_intel.projecte.api.event;

import moze_intel.projecte.api.ItemInfo;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Fired on the server when a player is attempting to place an item in the condenser. Any listener returning {@code false}
 * stops the item being set.
 */
@FunctionalInterface
public interface PlayerAttemptCondenserSetEvent {

	Event<PlayerAttemptCondenserSetEvent> EVENT = EventFactory.createArrayBacked(PlayerAttemptCondenserSetEvent.class, listeners -> (player, sourceInfo, reducedInfo) -> {
		for (PlayerAttemptCondenserSetEvent listener : listeners) {
			if (!listener.allowCondenserSet(player, sourceInfo, reducedInfo)) {
				return false;
			}
		}
		return true;
	});

	/**
	 * @param player      The player who is attempting to put in the condenser slot.
	 * @param sourceInfo  The {@link ItemInfo} that the player is trying to condense.
	 * @param reducedInfo The "cleaned" {@link ItemInfo} that the player is trying to condense. This {@link ItemInfo} may have reduced NBT
	 *                    information.
	 *
	 * @return {@code false} to stop the item being set.
	 */
	boolean allowCondenserSet(@NotNull Player player, @NotNull ItemInfo sourceInfo, @NotNull ItemInfo reducedInfo);
}
