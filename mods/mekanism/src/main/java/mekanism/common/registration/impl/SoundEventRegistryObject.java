package mekanism.common.registration.impl;

import mekanism.common.registration.MekanismRegistryEntry;
import mekanism.api.annotations.NothingNullByDefault;
import mekanism.api.text.ILangEntry;
import mekanism.common.registration.WrappedRegistryObject;
import net.minecraft.Util;
import net.minecraft.sounds.SoundEvent;

@NothingNullByDefault
public class SoundEventRegistryObject<SOUND extends SoundEvent> extends WrappedRegistryObject<SOUND> implements ILangEntry {

    private final String translationKey;

    public SoundEventRegistryObject(MekanismRegistryEntry<SOUND> registryObject) {
        super(registryObject);
        translationKey = Util.makeDescriptionId("sound_event", this.registryObject.getId());
    }

    @Override
    public String getTranslationKey() {
        return translationKey;
    }
}