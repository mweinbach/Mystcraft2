package moze_intel.projecte.utils;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * An in-game key mapping that may require Shift. Upstream used Forge's key modifiers so Shift+X (helmet) and X (boots)
 * can share a key; vanilla delivers a key to only one mapping and has no modifiers. Rather than patch vanilla's key
 * handling (which other mods patch too), each mapping polls its own key once per client tick, before tick listeners
 * read {@link #consumeClick()}, and counts its presses itself; vanilla's own press count is drained and ignored. A
 * Shift mapping that is held wins over an unmodified mapping on the same key, as in Forge. The modifier is fixed: the
 * vanilla controls screen can rebind the key but not the modifier.
 */
public class PEKeyMapping extends KeyMapping {

	private static final List<PEKeyMapping> ALL = new ArrayList<>();
	private static boolean ticking;

	private final boolean requiresShift;
	private boolean down;
	private int clicks;

	public PEKeyMapping(String description, boolean requiresShift, int keyCode, String category) {
		super(description, InputConstants.Type.KEYSYM, keyCode, category);
		this.requiresShift = requiresShift;
		ALL.add(this);
		if (!ticking) {
			ticking = true;
			ClientTickEvents.START_CLIENT_TICK.register(client -> ALL.forEach(PEKeyMapping::tick));
		}
	}

	private void tick() {
		while (super.consumeClick()) {
			// Vanilla's count would only be stale; this mapping counts its own presses.
		}
		boolean nowDown = isPhysicallyDown() && isActiveNow();
		if (nowDown && !down) {
			clicks++;
		}
		down = nowDown;
	}

	private boolean isPhysicallyDown() {
		InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(this);
		if (key.equals(InputConstants.UNKNOWN)) {
			return false;
		}
		long window = Minecraft.getInstance().getWindow().getWindow();
		return switch (key.getType()) {
			case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
			case MOUSE -> GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
			case SCANCODE -> super.isDown();
		};
	}

	private boolean isActiveNow() {
		if (Minecraft.getInstance().screen != null) {
			return false;
		}
		if (requiresShift) {
			return Screen.hasShiftDown();
		}
		InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(this);
		for (PEKeyMapping other : ALL) {
			if (other != this && other.requiresShift && Screen.hasShiftDown() && key.equals(KeyBindingHelper.getBoundKeyOf(other))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean isDown() {
		return down;
	}

	@Override
	public boolean consumeClick() {
		if (clicks == 0) {
			return false;
		}
		clicks--;
		return true;
	}

	@Override
	public Component getTranslatedKeyMessage() {
		Component key = super.getTranslatedKeyMessage();
		return requiresShift ? Component.literal("Shift + ").append(key) : key;
	}
}
