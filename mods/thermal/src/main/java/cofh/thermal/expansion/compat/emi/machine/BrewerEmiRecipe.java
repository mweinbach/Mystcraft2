package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineBrewerScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code BrewerRecipeCategory}.
 */
public class BrewerEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public BrewerEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineBrewerScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_DROP, 78, 24, firstInputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 24, 10);
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 115, 10);
        speed(widgets, Drawables.SCALE_ALCHEMY, 52, 34);

        slot(widgets, inputItem(0), 52, 15);
        inputTank(widgets, 0, 25, 11, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 25, 11);
        outputTank(widgets, 0, 116, 11, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 116, 11);
    }

}
