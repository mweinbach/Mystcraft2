package cofh.thermalexpansion.compat.emi;

import cofh.thermal.core.compat.emi.TCoreEmiPlugin;
import cofh.thermal.expansion.client.gui.dynamo.DynamoMagmaticScreen;
import cofh.thermal.expansion.client.gui.machine.MachineBottlerScreen;
import cofh.thermal.lib.compat.emi.ThermalMachineEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import cofh.thermalexpansion.init.TEEnchanter;
import cofh.thermalexpansion.util.recipes.machine.EnchanterRecipe;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import cofh.thermal.expansion.client.gui.dynamo.DynamoNumismaticScreen;
import cofh.thermal.lib.compat.emi.Drawables;
import cofh.thermal.lib.compat.emi.ThermalEmiCategory;
import cofh.thermal.lib.compat.emi.ThermalFuelEmiRecipe;
import cofh.thermal.lib.util.recipes.ThermalFuel;
import cofh.thermalexpansion.init.TEDynamos;
import cofh.thermalexpansion.util.recipes.dynamo.EnervationFuel;
import cofh.thermalexpansion.util.recipes.dynamo.ReactantFuel;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

import static cofh.lib.util.Constants.TANK_MEDIUM;

/**
 * EMI categories of the 1.12 legacy machines modern Thermal lacks (1.12 had JEI categories for them): Reactant and
 * Enervation Dynamo fuels, drawn like modern Thermal's dynamo fuel categories, and the Arcane Ensorcellator (standard and,
 * with the Recombinant Focus, empowered recipes), drawn like modern Thermal's machine categories.
 */
public class TEMachineEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {

        RecipeManager recipes = registry.getRecipeManager();
        ThermalEmiCategory reactant = TCoreEmiPlugin.category(registry, new ResourceLocation("thermalexpansion", "reactant_fuel"), TEDynamos.DYNAMO_REACTANT.get());
        for (ReactantFuel fuel : recipes.getAllRecipesFor(TEDynamos.REACTANT_FUEL)) {
            if (!fuel.getInputItems().isEmpty() && !fuel.getInputFluids().isEmpty()) {
                registry.addRecipe(new ReactantFuelEmiRecipe(reactant, fuel));
            }
        }
        ThermalEmiCategory enervation = TCoreEmiPlugin.category(registry, new ResourceLocation("thermalexpansion", "enervation_fuel"), TEDynamos.DYNAMO_ENERVATION.get());
        for (EnervationFuel fuel : recipes.getAllRecipesFor(TEDynamos.ENERVATION_FUEL)) {
            registry.addRecipe(new EnervationFuelEmiRecipe(enervation, fuel));
        }

        ThermalEmiCategory enchanter = TCoreEmiPlugin.category(registry, new ResourceLocation("thermalexpansion", "enchanter"), TEEnchanter.MACHINE_ENCHANTER.get());
        for (EnchanterRecipe recipe : recipes.getAllRecipesFor(TEEnchanter.ENCHANTER)) {
            registry.addRecipe(new EnchanterEmiRecipe(enchanter, recipe));
        }
        ThermalEmiCategory empowered = new ThermalEmiCategory(new ResourceLocation("thermalexpansion", "enchanter_empowered"), new ItemStack(TEEnchanter.EMPOWERED_AUGMENT.get()),
                Component.translatable(TEEnchanter.MACHINE_ENCHANTER.get().getDescriptionId()).append(": ").append(Component.translatable(TEEnchanter.EMPOWERED_AUGMENT.get().getDescriptionId())));
        registry.addCategory(empowered);
        registry.addWorkstation(empowered, EmiStack.of(TEEnchanter.MACHINE_ENCHANTER.get()));
        registry.addWorkstation(empowered, EmiStack.of(TEEnchanter.EMPOWERED_AUGMENT.get()));
        for (EnchanterRecipe recipe : recipes.getAllRecipesFor(TEEnchanter.ENCHANTER_EMPOWERED)) {
            registry.addRecipe(new EnchanterEmiRecipe(empowered, recipe));
        }
    }

    /** An Arcane Ensorcellator recipe: arcana and reagent, the experience tank, the enchanted output. */
    static class EnchanterEmiRecipe extends ThermalMachineEmiRecipe<ThermalRecipe> {

        EnchanterEmiRecipe(EmiRecipeCategory category, ThermalRecipe recipe) {

            super(category, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            background(widgets, MachineBottlerScreen.TEXTURE, 26, 11, 124, 62, 16);
            drawEnergy(widgets);
            progress(widgets, Drawables.PROGRESS_ARROW, 78, 24, firstInputFluid());
            drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 24, 10);
            drawable(widgets, Drawables.getSlot(Drawables.SLOT), 51, 39);
            speed(widgets, Drawables.SCALE_BOOK, 82, 44);

            slot(widgets, inputItem(0), 52, 15);
            slot(widgets, inputItem(1), 52, 40);
            itemOutputs(widgets, new int[][]{{115, 24}}, false);
            inputTank(widgets, 0, 25, 11, 40, TANK_MEDIUM);
            tankOverlay(widgets, Drawables.TANK_MEDIUM, 25, 11);
        }

    }

    /** A reaction: the reactant beside the fluid dynamo's tank. */
    static class ReactantFuelEmiRecipe extends ThermalFuelEmiRecipe<ThermalFuel> {

        ReactantFuelEmiRecipe(EmiRecipeCategory category, ThermalFuel fuel) {

            super(category, fuel);
            inputs.add(ingredient(recipe.getInputItems().get(0)));
            inputs.add(fluid(recipe.getInputFluids().get(0)));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            dynamoBackground(widgets, DynamoMagmaticScreen.TEXTURE);
            drawFuel(widgets, Drawables.SCALE_FLAME_GREEN);
            drawable(widgets, Drawables.getSlot(Drawables.SLOT), 7, 23);
            slot(widgets, inputs.get(0), 8, 24);
            drawable(widgets, Drawables.getTank(Drawables.TANK_MEDIUM), 33, 10);
            tank(widgets, inputs.get(1), 34, 11, 16, 40, tankSize(TANK_MEDIUM), false, firstFluid(recipe.getInputFluids()));
            tankOverlay(widgets, Drawables.TANK_MEDIUM, 34, 11);
        }

    }

    /** An Enervation Dynamo fuel item. */
    static class EnervationFuelEmiRecipe extends ThermalFuelEmiRecipe<ThermalFuel> {

        EnervationFuelEmiRecipe(EmiRecipeCategory category, ThermalFuel fuel) {

            super(category, fuel);
            inputs.add(ingredient(recipe.getInputItems().get(0)));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {

            dynamoBackground(widgets, DynamoNumismaticScreen.TEXTURE);
            drawFuel(widgets, Drawables.SCALE_FLUX);
            slot(widgets, inputs.get(0), 34, 24);
        }

    }

}
