package mekanism.common.registration.impl;

import mekanism.common.registration.MekanismRegistryEntry;
import com.mojang.serialization.Codec;
import mekanism.common.registration.WrappedRegistryObject;
import ports.mekanism.fabric.common.world.StructureModifier;

public class StructureModifierSerializerRegistryObject<T extends StructureModifier> extends WrappedRegistryObject<Codec<T>> {

    public StructureModifierSerializerRegistryObject(MekanismRegistryEntry<Codec<T>> registryObject) {
        super(registryObject);
    }
}