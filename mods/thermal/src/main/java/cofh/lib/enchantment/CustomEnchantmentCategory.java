package cofh.lib.enchantment;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

import java.util.function.Predicate;

/**
 * Port: Forge's {@code EnchantmentCategory.create(name, predicate)}. Fabric cannot add constants to the vanilla
 * {@link EnchantmentCategory} enum, so a {@link EnchantmentCoFH} built with one of these passes the vanilla
 * {@link #base()} category to {@code Enchantment} (vanilla only reads it to list enchanted books in creative tabs) and
 * tests items with {@link #canEnchant(Item)} wherever the category is asked: {@code Enchantment#canEnchant} (anvil,
 * loot, commands) and the enchanting table ({@code IEnchantmentHooks#categoryCanEnchant}).
 */
public record CustomEnchantmentCategory(String name, EnchantmentCategory base, Predicate<Item> predicate) {

    public boolean canEnchant(Item item) {

        return predicate.test(item);
    }

}
