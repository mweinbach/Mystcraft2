package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineChillerScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code ChillerRecipeCategory}.
 */
public class ChillerEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public ChillerEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineChillerScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 78, 24, firstInputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 24, 10);
        speed(widgets, Drawables.SCALE_SNOWFLAKE, 52, 34);

        slot(widgets, inputItem(0), 52, 15);
        itemOutputs(widgets, new int[][]{{115, 24}}, false);
        inputTank(widgets, 0, 25, 11, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 25, 11);
    }

}
