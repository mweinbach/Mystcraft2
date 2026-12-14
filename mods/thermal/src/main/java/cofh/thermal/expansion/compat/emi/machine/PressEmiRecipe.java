package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachinePressScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_SMALL;

/**
 * Upstream's JEI {@code PressRecipeCategory}.
 */
public class PressEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public PressEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachinePressScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 69, 24, firstOutputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 140, 10);
        speed(widgets, Drawables.SCALE_COMPACT, 43, 24);

        slot(widgets, inputItem(0), 43, 6);
        slot(widgets, inputItem(1), 43, 42);
        itemOutputs(widgets, new int[][]{{106, 24}}, false);
        outputTank(widgets, 0, 141, 11, 40, TANK_SMALL);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 141, 11);
    }

}
