package moze_intel.projecte.api.event;

import java.util.UUID;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import org.jetbrains.annotations.NotNull;

/**
 * Fired on the server after a player's transmutation knowledge is changed.
 */
@FunctionalInterface
public interface PlayerKnowledgeChangeEvent {

	Event<PlayerKnowledgeChangeEvent> EVENT = EventFactory.createArrayBacked(PlayerKnowledgeChangeEvent.class, playerUUID -> {
	}, listeners -> playerUUID -> {
		for (PlayerKnowledgeChangeEvent listener : listeners) {
			listener.onKnowledgeChange(playerUUID);
		}
	});

	/**
	 * @param playerUUID The UUID of the player whose knowledge changed. The associated player may or may not be logged in.
	 */
	void onKnowledgeChange(@NotNull UUID playerUUID);
}
