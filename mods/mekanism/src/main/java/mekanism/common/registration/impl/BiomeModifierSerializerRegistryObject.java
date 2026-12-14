package mekanism.common.registration.impl;

import mekanism.common.registration.MekanismRegistryEntry;
import com.mojang.serialization.Codec;
import mekanism.common.registration.WrappedRegistryObject;
import ports.mekanism.fabric.common.world.BiomeModifier;

public class BiomeModifierSerializerRegistryObject<T extends BiomeModifier> extends WrappedRegistryObject<Codec<T>> {

    public BiomeModifierSerializerRegistryObject(MekanismRegistryEntry<Codec<T>> registryObject) {
        super(registryObject);
    }
}