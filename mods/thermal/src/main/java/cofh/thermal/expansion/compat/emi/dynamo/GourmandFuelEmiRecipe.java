package cofh.thermal.expansion.compat.emi.dynamo;

import cofh.thermal.expansion.client.gui.dynamo.DynamoGourmandScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalFuelEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalFuel;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

/**
 * Upstream's JEI {@code GourmandFuelCategory}.
 */
public class GourmandFuelEmiRecipe extends ThermalFuelEmiRecipe<ThermalFuel> {

    public GourmandFuelEmiRecipe(EmiRecipeCategory category, ThermalFuel fuel) {

        super(category, fuel);
        inputs.add(ingredient(recipe.getInputItems().get(0)));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        dynamoBackground(widgets, DynamoGourmandScreen.TEXTURE);
        drawFuel(widgets, Drawables.SCALE_ALCHEMY);

        slot(widgets, inputs.get(0), 34, 24);
    }

}
