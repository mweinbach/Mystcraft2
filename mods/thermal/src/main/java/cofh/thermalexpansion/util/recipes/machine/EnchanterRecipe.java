package cofh.thermalexpansion.util.recipes.machine;

import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import cofh.thermalexpansion.init.TEEnchanter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * An Arcane Ensorcellator recipe (1.12 {@code EnchanterManager.EnchanterRecipe}): an arcana (primary input, usually a
 * book) and a reagent, plus Liquid Experience, make an enchanted item. {@code thermalexpansion:enchanter} recipes run
 * normally; {@code thermalexpansion:enchanter_empowered} ones (1.12's commented-out "Empowered" type, finished by the
 * port) only with a Recombinant Focus installed. The ingredient list is arcana, reagent, experience fluid.
 */
public class EnchanterRecipe extends ThermalRecipe {

    protected final boolean empowered;

    public EnchanterRecipe(ResourceLocation recipeId, int energy, float experience, List<Ingredient> inputItems, List<FluidIngredient> inputFluids, List<ItemStack> outputItems, List<Float> outputItemChances, List<FluidStack> outputFluids, boolean empowered) {

        super(recipeId, energy, experience, inputItems, inputFluids, outputItems, outputItemChances, outputFluids);
        this.empowered = empowered;
    }

    public static EnchanterRecipe standard(ResourceLocation recipeId, int energy, float experience, List<Ingredient> inputItems, List<FluidIngredient> inputFluids, List<ItemStack> outputItems, List<Float> outputItemChances, List<FluidStack> outputFluids) {

        return new EnchanterRecipe(recipeId, energy, experience, inputItems, inputFluids, outputItems, outputItemChances, outputFluids, false);
    }

    public static EnchanterRecipe empowered(ResourceLocation recipeId, int energy, float experience, List<Ingredient> inputItems, List<FluidIngredient> inputFluids, List<ItemStack> outputItems, List<Float> outputItemChances, List<FluidStack> outputFluids) {

        return new EnchanterRecipe(recipeId, energy, experience, inputItems, inputFluids, outputItems, outputItemChances, outputFluids, true);
    }

    public boolean isEmpowered() {

        return empowered;
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {

        return empowered ? TEEnchanter.ENCHANTER_EMPOWERED_SERIALIZER : TEEnchanter.ENCHANTER_SERIALIZER;
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {

        return empowered ? TEEnchanter.ENCHANTER_EMPOWERED : TEEnchanter.ENCHANTER;
    }

}
