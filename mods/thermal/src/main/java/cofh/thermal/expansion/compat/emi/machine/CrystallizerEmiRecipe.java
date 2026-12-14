package cofh.thermal.expansion.compat.emi.machine;

import cofh.thermal.expansion.client.gui.machine.MachineCrystallizerScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code CrystallizerRecipeCategory}.
 */
public class CrystallizerEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

    public CrystallizerEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

        super(category, recipe);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, MachineCrystallizerScreen.TEXTURE, 26, 11, 144, 62, 16);
        drawEnergy(widgets);
        progress(widgets, Drawables.PROGRESS_ARROW, 95, 24, firstInputFluid());
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 24, 10);
        speed(widgets, Drawables.SCALE_ALCHEMY, 61, 34);

        slot(widgets, inputItem(0), 52, 15);
        if (recipe.getInputItems().size() > 1) {
            slot(widgets, inputItem(1), 70, 15);
        }
        itemOutputs(widgets, new int[][]{{133, 24}}, false);
        inputTank(widgets, 0, 25, 11, 40, TANK_MEDIUM);
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 25, 11);
    }

}
