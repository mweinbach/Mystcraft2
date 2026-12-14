package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineFurnaceScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

/**
 * Upstream's JEI {@code FurnaceRecipeCategory}.
 */
public class FurnaceEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public FurnaceEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineFurnaceScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 69, 24, null);
        speed(widgets, Drawables.SCALE_FLAME, 43, 33);

        slot(widgets, inputItem(0), 43, 15);
        itemOutputs(widgets, new int[][]{{106, 24}}, false);
    }

}
