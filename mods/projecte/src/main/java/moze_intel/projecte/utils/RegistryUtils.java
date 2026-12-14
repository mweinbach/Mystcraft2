package moze_intel.projecte.utils;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;

public class RegistryUtils {

    private RegistryUtils() {
    }

    public static ResourceLocation getName(Item element) {
        return getName(Registry.ITEM, element);
    }

    public static String getPath(Item element) {
        return getName(element).getPath();
    }

    public static ResourceLocation getName(Block element) {
        return getName(Registry.BLOCK, element);
    }

    public static String getPath(Block element) {
        return getName(element).getPath();
    }

    public static ResourceLocation getName(EntityType<?> element) {
        return getName(Registry.ENTITY_TYPE, element);
    }

    public static ResourceLocation getName(Potion element) {
        return getName(Registry.POTION, element);
    }

    public static ResourceLocation getName(RecipeSerializer<?> element) {
        return getName(Registry.RECIPE_SERIALIZER, element);
    }

    private static <T> ResourceLocation getName(Registry<T> registry, T element) {
        return registry.getKey(element);
    }
}