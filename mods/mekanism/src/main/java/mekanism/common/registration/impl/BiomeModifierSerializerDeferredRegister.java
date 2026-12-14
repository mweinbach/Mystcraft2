package mekanism.common.registration.impl;

import mekanism.common.registration.ForgeOnlyRegistries;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import mekanism.common.registration.WrappedDeferredRegister;
import ports.mekanism.fabric.common.world.BiomeModifier;

public class BiomeModifierSerializerDeferredRegister extends WrappedDeferredRegister<Codec<? extends BiomeModifier>> {

    public BiomeModifierSerializerDeferredRegister(String modid) {
        super(modid, ForgeOnlyRegistries.BIOME_MODIFIER_SERIALIZERS);
    }

    public <T extends BiomeModifier> BiomeModifierSerializerRegistryObject<T> register(String name, Supplier<Codec<T>> sup) {
        return register(name, sup, BiomeModifierSerializerRegistryObject::new);
    }
}