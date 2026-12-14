package moze_intel.projecte.api.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/**
 * Fired on the server after all EMC values are recalculated.
 * <p>
 * Register a listener with {@code EMCRemapEvent.EVENT.register(() -> ...)}.
 */
@FunctionalInterface
public interface EMCRemapEvent {

	Event<EMCRemapEvent> EVENT = EventFactory.createArrayBacked(EMCRemapEvent.class, () -> {
	}, listeners -> () -> {
		for (EMCRemapEvent listener : listeners) {
			listener.onRemap();
		}
	});

	void onRemap();
}
