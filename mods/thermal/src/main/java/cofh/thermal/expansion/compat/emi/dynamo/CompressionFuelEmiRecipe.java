package cofh.thermal.expansion.compat.emi.dynamo;

import cofh.thermal.expansion.client.gui.dynamo.DynamoCompressionScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalFuelEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalFuel;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code CompressionFuelCategory}.
 */
public class CompressionFuelEmiRecipe extends ThermalFuelEmiRecipe<ThermalFuel> {

    public CompressionFuelEmiRecipe(EmiRecipeCategory category, ThermalFuel fuel) {

        super(category, fuel);
        inputs.add(fluid(recipe.getInputFluids().get(0)));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        dynamoBackground(widgets, DynamoCompressionScreen.TEXTURE);
        drawFuel(widgets, Drawables.SCALE_FLAME);
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 33, 10);

        tank(widgets, inputs.get(0), 34, 11, 16, 40, tankSize(TANK_MEDIUM), false, firstFluid(recipe.getInputFluids()));
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 34, 11);
    }

}
