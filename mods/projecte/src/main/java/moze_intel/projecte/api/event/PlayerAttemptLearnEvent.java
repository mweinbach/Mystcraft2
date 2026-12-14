package moze_intel.projecte.api.event;

import moze_intel.projecte.api.ItemInfo;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Fired on the server when a player is attempting to learn a new item. Any listener returning {@code false} stops the player
 * learning it.
 */
@FunctionalInterface
public interface PlayerAttemptLearnEvent {

	Event<PlayerAttemptLearnEvent> EVENT = EventFactory.createArrayBacked(PlayerAttemptLearnEvent.class, listeners -> (player, sourceInfo, reducedInfo) -> {
		for (PlayerAttemptLearnEvent listener : listeners) {
			if (!listener.allowLearn(player, sourceInfo, reducedInfo)) {
				return false;
			}
		}
		return true;
	});

	/**
	 * @param player      The player who is attempting to learn a new item.
	 * @param sourceInfo  The {@link ItemInfo} that the player is trying to learn.
	 * @param reducedInfo The "cleaned" {@link ItemInfo} that the player is trying to learn. This {@link ItemInfo} may have reduced NBT
	 *                    information.
	 *
	 * @return {@code false} to stop the player learning the item.
	 */
	boolean allowLearn(@NotNull Player player, @NotNull ItemInfo sourceInfo, @NotNull ItemInfo reducedInfo);
}
