package cofh.thermalexpansion.util.managers.device;

import cofh.thermal.lib.util.managers.IManager;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thermal Expansion 1.12's {@code FactorizerManager}: Combine recipes (n items into one) and Split recipes (the reverse).
 * As in 1.12 it adds sandstone, red sandstone and glowstone (Combine only) and quartz blocks (both ways), then every
 * 3x3 crafting recipe made of nine identical items (both ways: storage blocks, nuggets to ingots and the like). 1.12
 * also scanned ore dictionary {@code ingot}/{@code nugget}/{@code block} names; modern ingots, nuggets and blocks are
 * covered by their 3x3 crafting recipes. Rebuilt from the recipe manager on every reload (server and client, like the
 * Thermal machine managers), so data-pack recipes are picked up.
 */
public final class FactorizerManager implements IManager {

    private static final FactorizerManager INSTANCE = new FactorizerManager();

    private final Map<Item, FactorizerRecipe> recipeMap = new LinkedHashMap<>();
    private final Map<Item, FactorizerRecipe> recipeMapReverse = new LinkedHashMap<>();

    public static FactorizerManager instance() {

        return INSTANCE;
    }

    private FactorizerManager() {

    }

    @Nullable
    public static FactorizerRecipe getRecipe(ItemStack input, boolean reverse) {

        if (input.isEmpty()) {
            return null;
        }
        return (reverse ? INSTANCE.recipeMapReverse : INSTANCE.recipeMap).get(input.getItem());
    }

    public static boolean recipeExists(ItemStack input, boolean reverse) {

        return getRecipe(input, reverse) != null;
    }

    public static List<FactorizerRecipe> getRecipeList(boolean reverse) {

        return new ArrayList<>((reverse ? INSTANCE.recipeMapReverse : INSTANCE.recipeMap).values());
    }

    @Override
    public void refresh(RecipeManager recipeManager) {

        recipeMap.clear();
        recipeMapReverse.clear();

        addRecipe(new ItemStack(Items.SAND, 4), new ItemStack(Items.SANDSTONE), false);
        addRecipe(new ItemStack(Items.RED_SAND, 4), new ItemStack(Items.RED_SANDSTONE), false);
        addRecipe(new ItemStack(Items.GLOWSTONE_DUST, 4), new ItemStack(Items.GLOWSTONE), false);
        addDefaultRecipe(new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ_BLOCK), 4);

        for (CraftingRecipe recipe : recipeManager.getAllRecipesFor(RecipeType.CRAFTING)) {
            NonNullList<Ingredient> ingredients;
            if (recipe instanceof ShapedRecipe shaped) {
                if (shaped.getWidth() != 3 || shaped.getHeight() != 3) {
                    continue;
                }
                ingredients = shaped.getIngredients();
            } else if (recipe instanceof ShapelessRecipe shapeless) {
                ingredients = shapeless.getIngredients();
            } else {
                continue;
            }
            if (ingredients.size() != 9 || ingredients.get(0).getItems().length == 0) {
                continue;
            }
            ItemStack first = ingredients.get(0).getItems()[0];
            boolean match = true;
            for (int i = 1; i < ingredients.size() && match; ++i) {
                ItemStack[] stacks = ingredients.get(i).getItems();
                match = stacks.length > 0 && ItemStack.isSameItemSameTags(first, stacks[0]);
            }
            ItemStack output = recipe.getResultItem();
            if (match && !output.isEmpty() && output.getItem() != first.getItem()) {
                addDefaultRecipe(first, output, 9);
            }
        }
    }

    /* ADD RECIPES */
    @Nullable
    public FactorizerRecipe addRecipe(ItemStack input, ItemStack output, boolean reverse) {

        if (input.isEmpty() || output.isEmpty() || recipeExists(input, reverse)) {
            return null;
        }
        FactorizerRecipe recipe = new FactorizerRecipe(input.copy(), output.copy());
        (reverse ? recipeMapReverse : recipeMap).put(input.getItem(), recipe);
        return recipe;
    }

    @Nullable
    public FactorizerRecipe removeRecipe(ItemStack input, boolean reverse) {

        return (reverse ? recipeMapReverse : recipeMap).remove(input.getItem());
    }

    public void addDefaultRecipe(ItemStack input, ItemStack output, int count) {

        if (input.isEmpty() || output.isEmpty()) {
            return;
        }
        ItemStack inputStack = input.copy();
        inputStack.setCount(count);
        if (!recipeExists(inputStack, false)) {
            addRecipe(inputStack, output, false);
        }
        if (!recipeExists(output, true)) {
            addRecipe(output, inputStack, true);
        }
    }

    /* RECIPE CLASS */
    public record FactorizerRecipe(ItemStack input, ItemStack output) {

        public ItemStack getInput() {

            return input;
        }

        public ItemStack getOutput() {

            return output;
        }

    }

}
