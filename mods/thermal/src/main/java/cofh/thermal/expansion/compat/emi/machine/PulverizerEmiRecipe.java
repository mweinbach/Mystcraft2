package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.core.util.managers.machine.PulverizerRecipeManager;
import cofh.thermal.expansion.client.gui.machine.MachinePulverizerScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

/**
 * Upstream's JEI {@code PulverizerRecipeCategory}.
 */
public class PulverizerEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public PulverizerEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
        addCatalysts(PulverizerRecipeManager.instance().getCatalysts());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachinePulverizerScreen.TEXTURE, 26, 11, 124, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 62, 24, null);
        speed(widgets, Drawables.SCALE_CRUSH, 34, 24);

        slot(widgets, inputItem(0), 34, 6);
        catalystSlot(widgets, 34, 42);
        itemOutputs(widgets, grid(97, 15), true);
    }

}
