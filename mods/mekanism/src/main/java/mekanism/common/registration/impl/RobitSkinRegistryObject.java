package mekanism.common.registration.impl;

import mekanism.common.registration.MekanismRegistryEntry;
import mekanism.api.providers.IRobitSkinProvider;
import mekanism.api.robit.RobitSkin;
import mekanism.common.registration.WrappedRegistryObject;
import org.jetbrains.annotations.NotNull;

public class RobitSkinRegistryObject<ROBIT_SKIN extends RobitSkin> extends WrappedRegistryObject<ROBIT_SKIN> implements IRobitSkinProvider {

    public RobitSkinRegistryObject(MekanismRegistryEntry<ROBIT_SKIN> registryObject) {
        super(registryObject);
    }

    @NotNull
    @Override
    public RobitSkin getSkin() {
        return get();
    }
}