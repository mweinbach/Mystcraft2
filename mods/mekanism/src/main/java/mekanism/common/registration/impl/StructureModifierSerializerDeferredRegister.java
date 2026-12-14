package mekanism.common.registration.impl;

import mekanism.common.registration.ForgeOnlyRegistries;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import mekanism.common.registration.WrappedDeferredRegister;
import ports.mekanism.fabric.common.world.StructureModifier;

public class StructureModifierSerializerDeferredRegister extends WrappedDeferredRegister<Codec<? extends StructureModifier>> {

    public StructureModifierSerializerDeferredRegister(String modid) {
        super(modid, ForgeOnlyRegistries.STRUCTURE_MODIFIER_SERIALIZERS);
    }

    public <T extends StructureModifier> StructureModifierSerializerRegistryObject<T> register(String name, Supplier<Codec<T>> sup) {
        return register(name, sup, StructureModifierSerializerRegistryObject::new);
    }
}