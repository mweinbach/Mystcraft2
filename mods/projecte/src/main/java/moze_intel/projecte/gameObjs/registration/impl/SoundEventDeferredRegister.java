package moze_intel.projecte.gameObjs.registration.impl;

import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.registration.WrappedDeferredRegister;
import net.minecraft.core.Registry;
import net.minecraft.sounds.SoundEvent;

public class SoundEventDeferredRegister extends WrappedDeferredRegister<SoundEvent> {

	public SoundEventDeferredRegister(String modid) {
		super(Registry.SOUND_EVENT, modid);
	}

	public SoundEventRegistryObject<SoundEvent> register(String name) {
		return register(name, () -> new SoundEvent(PECore.rl(name)), SoundEventRegistryObject::new);
	}
}