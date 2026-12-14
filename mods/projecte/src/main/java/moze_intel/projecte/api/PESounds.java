package moze_intel.projecte.api;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class PESounds {

	public static Supplier<SoundEvent> WIND = get("windmagic");
	public static Supplier<SoundEvent> WATER = get("watermagic");
	public static Supplier<SoundEvent> POWER = get("power");
	public static Supplier<SoundEvent> HEAL = get("heal");
	public static Supplier<SoundEvent> DESTRUCT = get("destruct");
	public static Supplier<SoundEvent> CHARGE = get("charge");
	public static Supplier<SoundEvent> UNCHARGE = get("uncharge");
	public static Supplier<SoundEvent> TRANSMUTE = get("transmute");

	private PESounds() {
	}

	/**
	 * Looks the sound event up in the registry when it is first used. Upstream returned Forge's {@code RegistryObject}.
	 */
	private static Supplier<SoundEvent> get(String name) {
		ResourceLocation id = new ResourceLocation(ProjectEAPI.PROJECTE_MODID, name);
		return () -> {
			SoundEvent sound = Registry.SOUND_EVENT.get(id);
			if (sound == null) {
				throw new IllegalStateException("Sound event " + id + " is not registered");
			}
			return sound;
		};
	}
}
