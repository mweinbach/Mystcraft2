package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineSawmillScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

/**
 * Upstream's JEI {@code SawmillRecipeCategory}.
 */
public class SawmillEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public SawmillEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineSawmillScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 62, 24, null);
        speed(widgets, Drawables.SCALE_SAW, 34, 33);

        slot(widgets, inputItem(0), 34, 15);
        itemOutputs(widgets, grid(97, 15), false);
    }

}
