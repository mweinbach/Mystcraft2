package cofh.thermal.lib.compat.emi;

import cofh.thermal.lib.util.recipes.ThermalFuel;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;

/**
 * Upstream's JEI {@code ThermalFuelCategory}: a dynamo fuel, with the duration scale at (70, 24) and the energy bar,
 * filling from the bottom, at (106, 10).
 */
public abstract class ThermalFuelEmiRecipe<T extends ThermalFuel> extends ThermalEmiRecipe<T> {

    protected static final int DURATION_X = 70;
    protected static final int DURATION_Y = 24;

    protected static final int ENERGY_X = 106;
    protected static final int ENERGY_Y = 10;

    protected ThermalFuelEmiRecipe(EmiRecipeCategory category, T fuel) {

        super(category, fuel, 164, 62);
    }

    /**
     * The dynamo screen's 70x62 background, padded 16 left and 78 right.
     */
    protected void dynamoBackground(WidgetHolder widgets, ResourceLocation texture) {

        background(widgets, texture, 26, 11, 70, 62, 16);
    }

    protected void drawFuel(WidgetHolder widgets, int durationScale) {

        energy(widgets, ENERGY_X, ENERGY_Y, recipe.getEnergy(), Direction.BOTTOM, false);
        speed(widgets, durationScale, DURATION_X, DURATION_Y);
    }

}
