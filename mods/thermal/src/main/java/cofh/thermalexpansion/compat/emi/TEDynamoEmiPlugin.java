package cofh.thermalexpansion.compat.emi;

import cofh.thermal.core.compat.emi.TCoreEmiPlugin;
import cofh.thermal.expansion.client.gui.dynamo.DynamoMagmaticScreen;
import cofh.thermal.expansion.client.gui.dynamo.DynamoNumismaticScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalEmiCategory;
import cofh.thermal.lib.compat.emi.ThermalFuelEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalFuel;
import cofh.thermalexpansion.init.TEDynamos;
import cofh.thermalexpansion.util.recipes.dynamo.EnervationFuel;
import cofh.thermalexpansion.util.recipes.dynamo.ReactantFuel;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * EMI categories of the 1.12 Reactant and Enervation Dynamo fuels (1.12 had JEI's {@code ReactantFuelCategory} and
 * {@code EnervationFuelCategory}), drawn like modern Thermal's dynamo fuel categories.
 */
public class TEDynamoEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        RecipeManager recipes = registry.getRecipeManager();
        ThermalEmiCategory reactant = TCoreEmiPlugin.category(registry, new ResourceLocation("thermalexpansion", "reactant_fuel"), TEDynamos.DYNAMO_REACTANT.get());
        for (ReactantFuel fuel : recipes.getAllRecipesFor(TEDynamos.REACTANT_FUEL)) {
            if (!fuel.getInputItems().isEmpty() && !fuel.getInputFluids().isEmpty()) {
                registry.addRecipe(new ReactantFuelEmiRecipe(reactant, fuel));
            }
        }
        ThermalEmiCategory enervation = TCoreEmiPlugin.category(registry, new ResourceLocation("thermalexpansion", "enervation_fuel"), TEDynamos.DYNAMO_ENERVATION.get());
        for (EnervationFuel fuel : recipes.getAllRecipesFor(TEDynamos.ENERVATION_FUEL)) {
            registry.addRecipe(new EnervationFuelEmiRecipe(enervation, fuel));
        }
    }

    /** A reaction: the reactant beside the fluid dynamo's tank. */
    static class ReactantFuelEmiRecipe extends ThermalFuelEmiRecipe<ThermalFuel> {

        ReactantFuelEmiRecipe(EmiRecipeCategory category, ThermalFuel fuel) {

            super(category, fuel);
            inputs.add(ingredient(recipe.getInputItems().get(0)));
            inputs.add(fluid(recipe.getInputFluids().get(0)));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            dynamoBackground(widgets, DynamoMagmaticScreen.TEXTURE);
            drawFuel(widgets, Drawables.SCALE_FLAME_GREEN);
            drawable(widgets, Drawables.getSlot(Drawables.SLOT), 7, 23);
            slot(widgets, inputs.get(0), 8, 24);
            drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 33, 10);
            tank(widgets, inputs.get(1), 34, 11, 16, 40, tankSize(TANK_MEDIUM), false, firstFluid(recipe.getInputFluids()));
            tankOverlay(widgets, Drawables.TANK_MEDIUM, 34, 11);
        }

    }

    /** An Enervation Dynamo fuel item. */
    static class EnervationFuelEmiRecipe extends ThermalFuelEmiRecipe<ThermalFuel> {

        EnervationFuelEmiRecipe(EmiRecipeCategory category, ThermalFuel fuel) {

            super(category, fuel);
            inputs.add(ingredient(recipe.getInputItems().get(0)));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            dynamoBackground(widgets, DynamoNumismaticScreen.TEXTURE);
            drawFuel(widgets, Drawables.SCALE_FLUX);
            slot(widgets, inputs.get(0), 34, 24);
        }

    }

}
