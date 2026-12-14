package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineRefineryScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;
import static cofh.lib.util.Constants.TANK_SMALL;

/**
 * Upstream's JEI {@code RefineryRecipeCategory}.
 */
public class RefineryEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public RefineryEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineRefineryScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_DROP, 57, 22, firstInputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_SMALL), 28, 5);
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 125, 11);
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 143, 11);
        speed(widgets, Drawables.SCALE_FLAME, 29, 40);

        itemOutputs(widgets, new int[][]{{97, 24}}, false);
        inputTank(widgets, 0, 29, 6, 32, TANK_SMALL);
        tankOverlay(widgets, Drawables.TANK_SMALL, 29, 6);
        outputTank(widgets, 0, 126, 12, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 126, 12);
        outputTank(widgets, 1, 144, 12, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 144, 12);
    }

}
