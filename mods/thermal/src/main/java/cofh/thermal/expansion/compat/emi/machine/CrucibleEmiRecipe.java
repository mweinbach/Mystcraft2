package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineCrucibleScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code CrucibleRecipeCategory}.
 */
public class CrucibleEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public CrucibleEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineCrucibleScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_DROP, 74, 24, firstOutputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 115, 10);
        speed(widgets, Drawables.SCALE_FLAME, 43, 33);

        slot(widgets, inputItem(0), 43, 15);
        outputTank(widgets, 0, 116, 11, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 116, 11);
    }

}
