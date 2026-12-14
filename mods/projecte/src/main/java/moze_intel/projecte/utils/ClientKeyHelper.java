package moze_intel.projecte.utils;

import com.google.common.collect.ImmutableBiMap;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.to_server.KeyPressPKT;
import moze_intel.projecte.utils.text.PELang;
import moze_intel.projecte.utils.text.TextComponentUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class ClientKeyHelper {

	private static ImmutableBiMap<KeyMapping, PEKeybind> mcToPe = ImmutableBiMap.of();
	private static ImmutableBiMap<PEKeybind, KeyMapping> peToMc = ImmutableBiMap.of();

	public static void keyPress(Minecraft minecraft) {
		for (KeyMapping k : mcToPe.keySet()) {
			while (k.consumeClick()) {
				PacketHandler.sendToServer(new KeyPressPKT(mcToPe.get(k)));
			}
		}
	}

	public static void registerKeyBindings() {
		ImmutableBiMap.Builder<KeyMapping, PEKeybind> builder = ImmutableBiMap.builder();
		addKeyBinding(builder, PEKeybind.HELMET_TOGGLE, true, GLFW.GLFW_KEY_X);
		addKeyBinding(builder, PEKeybind.BOOTS_TOGGLE, false, GLFW.GLFW_KEY_X);
		addKeyBinding(builder, PEKeybind.CHARGE, false, GLFW.GLFW_KEY_V);
		addKeyBinding(builder, PEKeybind.EXTRA_FUNCTION, false, GLFW.GLFW_KEY_C);
		addKeyBinding(builder, PEKeybind.FIRE_PROJECTILE, false, GLFW.GLFW_KEY_R);
		addKeyBinding(builder, PEKeybind.MODE, false, GLFW.GLFW_KEY_G);
		mcToPe = builder.build();
		peToMc = mcToPe.inverse();
		mcToPe.keySet().forEach(KeyBindingHelper::registerKeyBinding);
		ClientTickEvents.END_CLIENT_TICK.register(ClientKeyHelper::keyPress);
	}

	private static void addKeyBinding(ImmutableBiMap.Builder<KeyMapping, PEKeybind> builder, PEKeybind keyBind, boolean requiresShift, int keyCode) {
		//Fabric: PEKeyMapping replaces Forge's in-game conflict context and Shift modifier
		builder.put(new PEKeyMapping(keyBind.getTranslationKey(), requiresShift, keyCode,
						PELang.PROJECTE.getTranslationKey()), keyBind);
	}

	public static Component getKeyName(PEKeybind k) {
		if (peToMc.containsKey(k)) {
			return peToMc.get(k).getTranslatedKeyMessage();
		}
		//Fallback to the translation key of the key's function
		return TextComponentUtil.build(k);
	}
}