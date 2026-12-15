package cofh.thermalexpansion.util.managers.machine;

import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.util.managers.AbstractManager;
import cofh.thermal.lib.util.managers.IRecipeManager;
import cofh.thermal.lib.util.recipes.IThermalInventory;
import cofh.thermal.lib.util.recipes.internal.IMachineRecipe;
import cofh.thermal.lib.util.recipes.internal.SimpleMachineRecipe;
import cofh.thermalexpansion.init.TEEnchanter;
import cofh.thermalexpansion.util.recipes.machine.EnchanterRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static cofh.core.util.helpers.ItemHelper.cloneStack;

/**
 * Thermal Expansion 1.12's {@code EnchanterManager} on modern recipes. A recipe takes an arcana and a reagent in either
 * input slot (1.12 {@code isRecipeReversed}) and Liquid Experience from the tank. Arcana (1.12's {@code lockSet}) are
 * the recipes' primary inputs; with the Arcana Slot locked, the first slot accepts only those. 1.12 defaults: 20 RF/t,
 * 4,000-60,000 RF and 500-7,500 mB of experience over five enchantment tiers.
 */
public class EnchanterManager extends AbstractManager implements IRecipeManager {

    private static final EnchanterManager INSTANCE = new EnchanterManager();

    public static final int DEFAULT_ENERGY = 4000;

    protected final List<EnchanterRecipe> recipes = new ArrayList<>();
    protected final List<EnchanterRecipe> empoweredRecipes = new ArrayList<>();

    public static EnchanterManager instance() {

        return INSTANCE;
    }

    private EnchanterManager() {

        super(DEFAULT_ENERGY);
        this.basePower = 20;
    }

    public List<EnchanterRecipe> getRecipes(boolean empowered) {

        return empowered ? empoweredRecipes : recipes;
    }

    /** 1.12 {@code isItemArcana}: a primary input of some recipe. */
    public boolean isArcana(ItemStack stack) {

        return !stack.isEmpty() && (matchesAny(recipes, stack, 0) || matchesAny(empoweredRecipes, stack, 0));
    }

    /** 1.12 {@code isItemValid}: an input of some recipe. */
    public boolean validItem(ItemStack stack) {

        return isArcana(stack) || matchesAny(recipes, stack, 1) || matchesAny(empoweredRecipes, stack, 1);
    }

    public boolean validFluid(FluidStack fluid) {

        return !fluid.isEmpty() && (recipes.stream().anyMatch(r -> r.getInputFluids().get(0).test(fluid)) || empoweredRecipes.stream().anyMatch(r -> r.getInputFluids().get(0).test(fluid)));
    }

    private static boolean matchesAny(List<EnchanterRecipe> list, ItemStack stack, int index) {

        for (EnchanterRecipe recipe : list) {
            if (recipe.getInputItems().get(index).test(stack)) {
                return true;
            }
        }
        return false;
    }

    /** The recipe for two input stacks (either order), or {@code null}. */
    @Nullable
    public EnchanterRecipe getEnchanterRecipe(ItemStack first, ItemStack second, boolean empowered) {

        if (first.isEmpty() || second.isEmpty()) {
            return null;
        }
        if (empowered) {
            EnchanterRecipe recipe = find(empoweredRecipes, first, second);
            if (recipe != null) {
                return recipe;
            }
        }
        return find(recipes, first, second);
    }

    @Nullable
    private static EnchanterRecipe find(List<EnchanterRecipe> list, ItemStack first, ItemStack second) {

        for (EnchanterRecipe recipe : list) {
            if (recipe.getInputItems().get(0).test(first) && recipe.getInputItems().get(1).test(second)
                    || recipe.getInputItems().get(0).test(second) && recipe.getInputItems().get(1).test(first)) {
                return recipe;
            }
        }
        return null;
    }

    /** The machine recipe for the inventory's two input slots and tank, with the stacks actually in it. */
    @Nullable
    public IMachineRecipe getRecipe(IThermalInventory inventory, boolean empowered) {

        if (inventory.inputSlots().size() < 2 || inventory.inputTanks().isEmpty()) {
            return null;
        }
        ItemStack first = inventory.inputSlots().get(0).getItemStack();
        ItemStack second = inventory.inputSlots().get(1).getItemStack();
        EnchanterRecipe recipe = getEnchanterRecipe(first, second, empowered);
        if (recipe == null) {
            return null;
        }
        FluidStack[] fluids = recipe.getInputFluids().get(0).getFluids();
        if (fluids.length == 0) {
            return null;
        }
        FluidStack tank = inventory.inputTanks().get(0).getFluidStack();
        FluidStack fluid = recipe.getInputFluids().get(0).test(tank) ? new FluidStack(tank, fluids[0].getAmount()) : fluids[0].copy();
        int energy = Math.round(recipe.getEnergy() * getDefaultScale());
        return new SimpleMachineRecipe(energy, recipe.getXp(), List.of(cloneStack(first, 1), cloneStack(second, 1)), List.of(fluid), recipe.getOutputItems(), null, null);
    }

    // region IRecipeManager
    @Override
    public IMachineRecipe getRecipe(IThermalInventory inventory) {

        return getRecipe(inventory, false);
    }

    @Override
    public List<IMachineRecipe> getRecipeList() {

        return new ArrayList<>();
    }
    // endregion

    // region IManager
    @Override
    public void refresh(RecipeManager recipeManager) {

        recipes.clear();
        empoweredRecipes.clear();
        for (EnchanterRecipe recipe : recipeManager.getAllRecipesFor(TEEnchanter.ENCHANTER)) {
            if (recipe.getInputItems().size() == 2 && recipe.getInputFluids().size() == 1 && !recipe.getOutputItems().isEmpty()) {
                recipes.add(recipe);
            }
        }
        for (EnchanterRecipe recipe : recipeManager.getAllRecipesFor(TEEnchanter.ENCHANTER_EMPOWERED)) {
            if (recipe.getInputItems().size() == 2 && recipe.getInputFluids().size() == 1 && !recipe.getOutputItems().isEmpty()) {
                empoweredRecipes.add(recipe);
            }
        }
    }
    // endregion

}
