package mekanism.common.registration;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import ports.mekanism.fabric.common.world.BiomeModifier;
import ports.mekanism.fabric.common.world.StructureModifier;

/**
 * Port: keys of the registries Forge adds that vanilla and Fabric do not have. The Fabric loader adapter keeps their entries for the
 * port's own biome modifier and entity data serializer support.
 */
public final class ForgeOnlyRegistries {

    public static final ResourceKey<Registry<EntityDataSerializer<?>>> ENTITY_DATA_SERIALIZERS = key("entity_data_serializers");
    public static final ResourceKey<Registry<Codec<? extends BiomeModifier>>> BIOME_MODIFIER_SERIALIZERS = key("biome_modifier_serializers");
    public static final ResourceKey<Registry<Codec<? extends StructureModifier>>> STRUCTURE_MODIFIER_SERIALIZERS = key("structure_modifier_serializers");

    private ForgeOnlyRegistries() {
    }

    private static <T> ResourceKey<Registry<T>> key(String name) {
        return ResourceKey.createRegistryKey(new ResourceLocation("forge", name));
    }
}
