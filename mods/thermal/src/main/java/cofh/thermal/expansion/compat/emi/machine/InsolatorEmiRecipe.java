package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.core.util.managers.machine.InsolatorRecipeManager;
import cofh.thermal.expansion.client.gui.machine.MachineInsolatorScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code InsolatorRecipeCategory}.
 */
public class InsolatorEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public InsolatorEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
        addCatalysts(InsolatorRecipeManager.instance().getCatalysts());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineInsolatorScreen.TEXTURE, 26, 11, 130, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 76, 24, firstInputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 24, 10);
        speed(widgets, Drawables.SCALE_SUN, 52, 24);

        slot(widgets, inputItem(0), 52, 6);
        catalystSlot(widgets, 52, 42);
        itemOutputs(widgets, grid(106, 15), true);
        inputTank(widgets, 0, 25, 11, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 25, 11);
    }

}
