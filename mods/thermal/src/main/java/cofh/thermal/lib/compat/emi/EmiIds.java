package cofh.thermal.lib.compat.emi;

import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.util.recipes.ThermalFuel;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * EMI ids for recipes that are not in the recipe manager (converted vanilla recipes, potion bottling). Upstream names
 * those after one item ({@code bottler_bucket}, {@code disenchantment_enchanted_book}) or an identity hash, which
 * repeats and changes between runs; these ids are EMI synthetic ids ({@code namespace:/kind/...}) built from the
 * recipe's inputs and outputs, including potion and enchantment NBT, and made unique within one registration.
 */
public final class EmiIds {

    private final Set<ResourceLocation> used = new HashSet<>();

    /**
     * {@code namespace:/kind/part/part...}; a repeat gets {@code /2}, {@code /3}... in registration order.
     */
    public ResourceLocation unique(String namespace, String kind, List<String> parts) {

        StringBuilder path = new StringBuilder("/").append(kind);
        for (String part : parts) {
            path.append('/').append(part);
        }
        String base = sanitize(path.toString());
        ResourceLocation id = new ResourceLocation(namespace, base);
        for (int i = 2; !used.add(id); ++i) {
            id = new ResourceLocation(namespace, base + "/" + i);
        }
        return id;
    }

    public ResourceLocation recipe(String namespace, String kind, ThermalRecipe recipe) {

        List<String> parts = new ArrayList<>();
        recipe.getInputItems().forEach(ingredient -> parts.add(ingredient(ingredient)));
        recipe.getInputFluids().forEach(ingredient -> parts.add(fluid(ingredient)));
        parts.add("to");
        recipe.getOutputItems().forEach(stack -> parts.add(item(stack)));
        recipe.getOutputFluids().forEach(stack -> parts.add(fluid(stack)));
        return unique(namespace, kind, parts);
    }

    public ResourceLocation fuel(String namespace, String kind, ThermalFuel fuel) {

        List<String> parts = new ArrayList<>();
        fuel.getInputItems().forEach(ingredient -> parts.add(ingredient(ingredient)));
        fuel.getInputFluids().forEach(ingredient -> parts.add(fluid(ingredient)));
        return unique(namespace, kind, parts);
    }

    // region DESCRIPTIONS
    public static String item(ItemStack stack) {

        if (stack.isEmpty()) {
            return "empty";
        }
        StringBuilder out = new StringBuilder(id(Registry.ITEM.getKey(stack.getItem())));
        Potion potion = PotionUtils.getPotion(stack);
        if (potion != Potions.EMPTY) {
            out.append('/').append(id(Registry.POTION.getKey(potion)));
        }
        for (Map.Entry<Enchantment, Integer> enchantment : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            out.append('/').append(id(Registry.ENCHANTMENT.getKey(enchantment.getKey()))).append('_').append(enchantment.getValue());
        }
        return out.toString();
    }

    public static String ingredient(Ingredient ingredient) {

        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? "empty" : item(items[0]);
    }

    public static String fluid(FluidStack stack) {

        if (stack == null || stack.isEmpty()) {
            return "empty";
        }
        StringBuilder out = new StringBuilder(id(Registry.FLUID.getKey(stack.getFluid())));
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            Potion potion = PotionUtils.getPotion(tag);
            if (potion != Potions.EMPTY) {
                out.append('/').append(id(Registry.POTION.getKey(potion)));
            }
        }
        return out.toString();
    }

    public static String fluid(FluidIngredient ingredient) {

        FluidStack[] fluids = ingredient.getFluids();
        return fluids.length == 0 ? "empty" : fluid(fluids[0]);
    }

    private static String id(ResourceLocation id) {

        return id == null ? "unknown" : id.getNamespace() + "/" + id.getPath();
    }

    private static String sanitize(String path) {

        String clean = path.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
        while (clean.contains("//")) {
            clean = clean.replace("//", "/");
        }
        return clean;
    }
    // endregion
}
