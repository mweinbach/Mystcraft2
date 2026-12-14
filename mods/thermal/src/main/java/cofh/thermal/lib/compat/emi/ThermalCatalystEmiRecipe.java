package cofh.thermal.lib.compat.emi;

import cofh.thermal.lib.util.recipes.ThermalCatalyst;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;

import static cofh.lib.util.helpers.StringHelper.DF0;
import static cofh.lib.util.helpers.StringHelper.localize;

/**
 * Upstream's JEI {@code ThermalCatalystCategory}: a catalyst item and its four modifiers.
 */
public class ThermalCatalystEmiRecipe<T extends ThermalCatalyst> extends ThermalEmiRecipe<T> {

    public ThermalCatalystEmiRecipe(EmiRecipeCategory category, T catalyst) {

        super(category, catalyst, 164, 62);
        inputs.add(ingredient(catalyst.getIngredient()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        background(widgets, Drawables.JEI_TEXTURE, 26, 11, 140, 62, 16);
        drawable(widgets, Drawables.getSlot(Drawables.SLOT), 16, 22);
        slot(widgets, inputs.get(0), 17, 23);

        text(widgets, localize("info.thermal.primary_mod") + ": " + recipe.getPrimaryMod() + "x", 8);
        text(widgets, localize("info.thermal.secondary_mod") + ": " + recipe.getSecondaryMod() + "x", 20);
        text(widgets, localize("info.thermal.energy_mod") + ": " + recipe.getEnergyMod() + "x", 32);
        text(widgets, localize("info.thermal.use_chance") + ": " + DF0.format(recipe.getUseChance() * 100) + "%", 44);
    }

    private static void text(WidgetHolder widgets, String text, int y) {

        widgets.addText(Component.literal(text), 44, y, 0xFF606060, false);
    }

}
