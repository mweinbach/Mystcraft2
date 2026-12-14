package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineCentrifugeScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_SMALL;

/**
 * Upstream's JEI {@code CentrifugeRecipeCategory}.
 */
public class CentrifugeEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public CentrifugeEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineCentrifugeScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 62, 24, firstOutputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 140, 10);
        speed(widgets, Drawables.SCALE_SPIN, 34, 33);

        slot(widgets, inputItem(0), 34, 15);
        itemOutputs(widgets, grid(97, 15), false);
        outputTank(widgets, 0, 141, 11, 40, TANK_SMALL);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 141, 11);
    }

}
