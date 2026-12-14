package moze_intel.projecte.events;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Client hooks ProjectE needs where Fabric API has no callback, fired by ProjectE's client mixins.
 */
public final class PEClientEvents {

	private PEClientEvents() {
	}

	/**
	 * When the player's field of view modifier is computed (Forge's {@code ComputeFovModifierEvent}). Each listener gets the
	 * modifier the previous one returned.
	 */
	public static final Event<ComputeFov> COMPUTE_FOV = EventFactory.createArrayBacked(ComputeFov.class, listeners -> (player, fov) -> {
		for (ComputeFov listener : listeners) {
			fov = listener.modifyFov(player, fov);
		}
		return fov;
	});

	/**
	 * When the player left clicks without hitting a block or entity (Forge's {@code PlayerInteractEvent.LeftClickEmpty}).
	 */
	public static final Event<LeftClickEmpty> LEFT_CLICK_EMPTY = EventFactory.createArrayBacked(LeftClickEmpty.class, listeners -> player -> {
		for (LeftClickEmpty listener : listeners) {
			listener.onLeftClickEmpty(player);
		}
	});

	/**
	 * Before a new screen replaces the current one (Forge's {@code ScreenEvent.Opening}).
	 */
	public static final Event<ScreenOpening> SCREEN_OPENING = EventFactory.createArrayBacked(ScreenOpening.class, listeners -> (current, next) -> {
		for (ScreenOpening listener : listeners) {
			listener.onOpening(current, next);
		}
	});

	@FunctionalInterface
	public interface ComputeFov {

		float modifyFov(AbstractClientPlayer player, float fov);
	}

	@FunctionalInterface
	public interface LeftClickEmpty {

		void onLeftClickEmpty(LocalPlayer player);
	}

	@FunctionalInterface
	public interface ScreenOpening {

		void onOpening(@Nullable Screen current, @Nullable Screen next);
	}
}
