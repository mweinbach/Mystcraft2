package cofh.thermal.lib.compat.emi;

import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Upstream's JEI {@code ThermalRecipeCategory}: a machine recipe with the energy bar at (2, 10).
 */
public abstract class ThermalMachineEmiRecipe<T extends ThermalRecipe> extends ThermalEmiRecipe<T> {

    protected static final int ENERGY_X = 2;
    protected static final int ENERGY_Y = 10;

    /**
     * Most machine backgrounds are 124 pixels of the machine screen, padded 16 left and 24 right.
     */
    protected static final int WIDTH = 164;
    protected static final int HEIGHT = 62;

    /**
     * Upstream's four output slots, as a 2x2 grid whose top-left slot is at ({@code x}, {@code y}).
     */
    protected static int[][] grid(int x, int y) {

        return new int[][]{{x, y}, {x + 18, y}, {x, y + 18}, {x + 18, y + 18}};
    }

    protected ThermalMachineEmiRecipe(EmiRecipeCategory category, T recipe) {

        this(category, recipe, WIDTH, HEIGHT);
    }

    protected ThermalMachineEmiRecipe(EmiRecipeCategory category, T recipe, int width, int height) {

        super(category, recipe, width, height);
        for (int i = 0; i < recipe.getInputItems().size(); ++i) {
            inputs.add(inputItem(i));
        }
        for (int i = 0; i < recipe.getInputFluids().size(); ++i) {
            inputs.add(inputFluid(i));
        }
        addOutputs();
    }

    /**
     * Records the item outputs (with upstream's guaranteed counts) and then the fluid outputs.
     */
    protected void addOutputs() {

        List<ItemStack> items = recipe.getOutputItems();
        for (int i = 0; i < items.size(); ++i) {
            outputs.add(stack(displayedOutput(items.get(i), recipe.getOutputItemChances().get(i))));
        }
        for (FluidStack fluid : recipe.getOutputFluids()) {
            EmiStack stack = fluid(fluid);
            if (!stack.isEmpty()) {
                outputs.add(stack);
            }
        }
    }

    protected void addCatalysts(List<ItemStack> catalystItems) {

        if (recipe.isCatalyzable() && !catalystItems.isEmpty()) {
            catalysts.add(stacks(catalystItems));
        }
    }

    protected EmiIngredient inputItem(int index) {

        List<Ingredient> items = recipe.getInputItems();
        return index < items.size() ? ingredient(items.get(index)) : EmiStack.EMPTY;
    }

    protected EmiIngredient inputFluid(int index) {

        List<FluidIngredient> fluids = recipe.getInputFluids();
        return index < fluids.size() ? fluid(fluids.get(index)) : EmiStack.EMPTY;
    }

    protected EmiIngredient outputFluid(int index) {

        List<FluidStack> fluids = recipe.getOutputFluids();
        return index < fluids.size() ? fluid(fluids.get(index)) : EmiStack.EMPTY;
    }

    @Nullable
    protected FluidStack firstInputFluid() {

        return firstFluid(recipe.getInputFluids());
    }

    @Nullable
    protected FluidStack firstOutputFluid() {

        return recipe.getOutputFluids().isEmpty() ? null : recipe.getOutputFluids().get(0);
    }

    /**
     * Item output slots at upstream's positions, one per output.
     */
    protected void itemOutputs(WidgetHolder widgets, int[][] positions, boolean catalyzed) {

        List<ItemStack> items = recipe.getOutputItems();
        for (int i = 0; i < items.size() && i < positions.length; ++i) {
            float chance = recipe.getOutputItemChances().get(i);
            outputSlot(widgets, stack(displayedOutput(items.get(i), chance)), positions[i][0], positions[i][1],
                    catalyzed ? catalyzedOutputTooltip(chance, recipe.isCatalyzable()) : defaultOutputTooltip(chance));
        }
    }

    protected void inputTank(WidgetHolder widgets, int index, int x, int y, int tankHeight, int capacity) {

        List<FluidIngredient> fluids = recipe.getInputFluids();
        tank(widgets, inputFluid(index), x, y, 16, tankHeight, tankSize(capacity), false, index < fluids.size() ? firstFluid(fluids.subList(index, index + 1)) : null);
    }

    protected void outputTank(WidgetHolder widgets, int index, int x, int y, int tankHeight, int capacity) {

        List<FluidStack> fluids = recipe.getOutputFluids();
        tank(widgets, outputFluid(index), x, y, 16, tankHeight, tankSize(capacity), true, index < fluids.size() ? fluids.get(index) : null);
    }

    protected void drawEnergy(WidgetHolder widgets) {

        if (recipe.getEnergy() > 0) {
            energy(widgets, ENERGY_X, ENERGY_Y, recipe.getEnergy(), Direction.TOP, true);
        }
    }

}
