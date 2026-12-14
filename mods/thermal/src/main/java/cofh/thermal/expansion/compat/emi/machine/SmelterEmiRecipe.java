package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.core.util.managers.machine.SmelterRecipeManager;
import cofh.thermal.expansion.client.gui.machine.MachineSmelterScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

/**
 * Upstream's JEI {@code SmelterRecipeCategory}.
 */
public class SmelterEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public SmelterEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
        addCatalysts(SmelterRecipeManager.instance().getCatalysts());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineSmelterScreen.TEXTURE, 26, 11, 140, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 84, 24, null);
        speed(widgets, Drawables.SCALE_FLAME, 43, 24);

        int[][] inputSlots = {{43, 6}, {25, 6}, {61, 6}};
        for (int i = 0; i < recipe.getInputItems().size() && i < inputSlots.length; ++i) {
            slot(widgets, inputItem(i), inputSlots[i][0], inputSlots[i][1]);
        }
        catalystSlot(widgets, 43, 42);
        itemOutputs(widgets, grid(115, 15), true);
    }

}
