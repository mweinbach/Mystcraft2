package mekanism.common.util;

import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

public class RegistryUtils {

    private RegistryUtils() {
    }

    public static ResourceLocation getName(MenuType<?> element) {
        return getKeyOf(Registry.MENU, element);
    }

    public static ResourceLocation getName(ParticleType<?> element) {
        return getKeyOf(Registry.PARTICLE_TYPE, element);
    }

    public static ResourceLocation getName(Item element) {
        return getKeyOf(Registry.ITEM, element);
    }

    public static String getPath(Item element) {
        return getName(element).getPath();
    }

    public static ResourceLocation getName(Block element) {
        return getKeyOf(Registry.BLOCK, element);
    }

    public static String getNamespace(Block element) {
        return getName(element).getNamespace();
    }

    public static String getPath(Block element) {
        return getName(element).getPath();
    }

    public static ResourceLocation getName(Fluid element) {
        return getKeyOf(Registry.FLUID, element);
    }

    public static ResourceLocation getName(BlockEntityType<?> element) {
        return getKeyOf(Registry.BLOCK_ENTITY_TYPE, element);
    }

    public static ResourceLocation getName(EntityType<?> element) {
        return getKeyOf(Registry.ENTITY_TYPE, element);
    }

    public static ResourceLocation getName(RecipeSerializer<?> element) {
        return getKeyOf(Registry.RECIPE_SERIALIZER, element);
    }

    private static <T> ResourceLocation getKeyOf(Registry<T> registry, T element) {
        return registry.getKey(element);
    }

    /**
     * Port: replaces Forge's {@code RegistryManager.ACTIVE.getRegistry(name)} for the static registries.
     */
    @SuppressWarnings("unchecked")
    public static <T> Registry<T> registryByName(ResourceLocation name) {
        Registry<T> registry = (Registry<T>) Registry.REGISTRY.get(name);
        if (registry == null) {
            throw new IllegalArgumentException("Unknown registry " + name);
        }
        return registry;
    }

    @Nullable
    public static ResourceLocation getName(Object element) {
        ResourceLocation registryName = getName(Registry.REGISTRY, element);
        return registryName == null ? getName(BuiltinRegistries.REGISTRY, element) : registryName;
    }

    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ResourceLocation getName(Registry<? extends Registry<?>> registries, Object element) {
        for (Registry<?> registry : registries) {
            //Note: We have to use getResourceKey as getKey for defaulted registries returns the default key
            Optional<ResourceKey<?>> resourceKey = ((Registry) registry).getResourceKey(element);
            if (resourceKey.isPresent()) {
                return resourceKey.get().location();
            }
        }
        return null;
    }
}