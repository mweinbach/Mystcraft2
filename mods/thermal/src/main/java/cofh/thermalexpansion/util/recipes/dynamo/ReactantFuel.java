package cofh.thermalexpansion.util.recipes.dynamo;

import cofh.lib.fluid.FluidIngredient;
import cofh.thermal.lib.util.recipes.ThermalFuel;
import cofh.thermalexpansion.init.TEDynamos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * A Reactant Dynamo reaction (1.12 {@code ReactantManager.Reaction}): one solid reactant and 100 mB of a fluid fuel make
 * {@code energy} RF. Recipe type {@code thermalexpansion:reactant_fuel}; the ingredient list holds the item and the
 * fluid.
 */
public class ReactantFuel extends ThermalFuel {

    public ReactantFuel(ResourceLocation recipeId, int energy, List<Ingredient> inputItems, List<FluidIngredient> inputFluids) {

        super(recipeId, energy, inputItems, inputFluids);
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {

        return TEDynamos.REACTANT_FUEL_SERIALIZER;
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {

        return TEDynamos.REACTANT_FUEL;
    }

}
