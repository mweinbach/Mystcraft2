package cofh.thermal.core.compat.emi.device;

import cofh.thermal.core.client.gui.device.DeviceTreeExtractorScreen;
import cofh.thermal.core.util.recipes.device.TreeExtractorMapping;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.world.item.ItemStack;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * Upstream's JEI {@code TreeExtractorCategory}: a tree of trunk and leaves and the fluid it yields.
 */
public class TreeExtractorEmiRecipe extends ThermalEmiRecipe<TreeExtractorMapping> {

    protected final EmiStack trunk;
    protected final EmiStack leaves;

    public TreeExtractorEmiRecipe(EmiRecipeCategory category, TreeExtractorMapping recipe) {

        super(category, recipe, 164, 62);
        trunk = stack(new ItemStack(recipe.getTrunk()));
        leaves = stack(new ItemStack(recipe.getLeaves()));

        inputs.add(trunk);
        inputs.add(leaves);
        outputs.add(fluid(recipe.getFluid()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, DeviceTreeExtractorScreen.TEXTURE, 86, 11, 80, 62, 16);
        drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 115, 10);
        fluidFill(widgets, 78, 24, recipe.getFluid(), 24, 16);
        drawable(widgets, Drawables.getProgressFill(Drawables.PROGRESS_DROP), 78, 24);
        animated(widgets, Drawables.getProgress(Drawables.PROGRESS_DROP), 78, 24, 100, Direction.LEFT, true);

        slot(widgets, trunk, 35, 41);
        slot(widgets, trunk, 35, 23);
        slot(widgets, leaves, 17, 14);
        slot(widgets, leaves, 35, 5);
        slot(widgets, leaves, 53, 14);

        tank(widgets, outputs.get(0), 116, 11, 16, 40, tankSize(TANK_MEDIUM), true, recipe.getFluid());
        tankOverlay(widgets, Drawables.TANK_MEDIUM, 116, 11);
    }

}
