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
 * An Enervation Dynamo fuel (1.12 {@code EnervationManager}): an item worth {@code energy} RF (redstone dust 64,000,
 * a block of redstone 640,000). Recipe type {@code thermalexpansion:enervation_fuel}. Items holding Redstone Flux are
 * drained without a recipe.
 */
public class EnervationFuel extends ThermalFuel {

    public EnervationFuel(ResourceLocation recipeId, int energy, List<Ingredient> inputItems, List<FluidIngredient> inputFluids) {

        super(recipeId, energy, inputItems, inputFluids);
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {

        return TEDynamos.ENERVATION_FUEL_SERIALIZER;
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {

        return TEDynamos.ENERVATION_FUEL;
    }

}
