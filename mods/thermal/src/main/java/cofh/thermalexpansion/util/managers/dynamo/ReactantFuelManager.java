package cofh.thermalexpansion.util.managers.dynamo;

import cofh.lib.fluid.FluidIngredient;
import cofh.lib.fluid.FluidStack;
import cofh.thermal.lib.util.managers.AbstractManager;
import cofh.thermal.lib.util.managers.IFuelManager;
import cofh.thermal.lib.util.recipes.IThermalInventory;
import cofh.thermal.lib.util.recipes.internal.BaseDynamoFuel;
import cofh.thermal.lib.util.recipes.internal.IDynamoFuel;
import cofh.thermalexpansion.init.TEDynamos;
import cofh.thermalexpansion.util.recipes.dynamo.ReactantFuel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Thermal Expansion 1.12's {@code ReactantManager} on modern recipes: reactions ({@code thermalexpansion:reactant_fuel})
 * pair a solid reactant with a fluid fuel; each one consumes one item and {@link #FLUID_AMOUNT} mB. 1.12's limits
 * (10,000 to 200,000,000 RF, default 100,000) are kept.
 */
public class ReactantFuelManager extends AbstractManager implements IFuelManager {

    private static final ReactantFuelManager INSTANCE = new ReactantFuelManager();

    public static final int DEFAULT_ENERGY = 100000;
    public static final int MIN_ENERGY = 10000;
    public static final int MAX_ENERGY = 200000000;
    /** 1.12 {@code TileDynamoReactant.fluidAmount}. */
    public static final int FLUID_AMOUNT = 100;

    protected final List<ReactantFuel> fuels = new ArrayList<>();

    public static ReactantFuelManager instance() {

        return INSTANCE;
    }

    private ReactantFuelManager() {

        super(DEFAULT_ENERGY);
        this.basePower = 40;
    }

    @Nullable
    public ReactantFuel getReaction(ItemStack reactant, FluidStack fluid) {

        if (reactant.isEmpty() || fluid.isEmpty()) {
            return null;
        }
        for (ReactantFuel fuel : fuels) {
            if (fuel.getInputItems().get(0).test(reactant) && fuel.getInputFluids().get(0).test(fluid)) {
                return fuel;
            }
        }
        return null;
    }

    /** RF of the reaction of {@code reactant} and {@code fluid}, or 0. */
    public int getEnergy(ItemStack reactant, FluidStack fluid) {

        ReactantFuel fuel = getReaction(reactant, fluid);
        return fuel == null ? 0 : Math.round(fuel.getEnergy() * getDefaultScale());
    }

    /** 1.12 {@code validReactant}: the item takes part in some reaction. */
    public boolean validReactant(ItemStack reactant) {

        return !reactant.isEmpty() && fuels.stream().anyMatch(f -> f.getInputItems().get(0).test(reactant));
    }

    /** 1.12 {@code validFluid}: the fluid takes part in some reaction. */
    public boolean validFluid(FluidStack fluid) {

        return !fluid.isEmpty() && fuels.stream().anyMatch(f -> f.getInputFluids().get(0).test(fluid));
    }

    public List<ReactantFuel> getReactions() {

        return fuels;
    }

    // region IManager
    @Override
    public void refresh(RecipeManager recipeManager) {

        fuels.clear();
        for (ReactantFuel fuel : recipeManager.getAllRecipesFor(TEDynamos.REACTANT_FUEL)) {
            if (!fuel.getInputItems().isEmpty() && !fuel.getInputFluids().isEmpty()) {
                fuels.add(fuel);
            }
        }
    }
    // endregion

    // region IFuelManager
    @Override
    public IDynamoFuel getFuel(IThermalInventory inventory) {

        if (inventory.inputSlots().isEmpty() || inventory.inputTanks().isEmpty()) {
            return null;
        }
        ItemStack item = inventory.inputSlots().get(0).getItemStack();
        FluidStack fluid = inventory.inputTanks().get(0).getFluidStack();
        ReactantFuel fuel = getReaction(item, fluid);
        return fuel == null ? null : new BaseDynamoFuel(getEnergy(item, fluid), List.of(item), List.of(fluid));
    }

    @Override
    public List<IDynamoFuel> getFuelList() {

        List<IDynamoFuel> list = new ArrayList<>();
        for (ReactantFuel fuel : fuels) {
            Ingredient item = fuel.getInputItems().get(0);
            FluidIngredient fluid = fuel.getInputFluids().get(0);
            list.add(new BaseDynamoFuel(Math.round(fuel.getEnergy() * getDefaultScale()), Arrays.asList(item.getItems()), Arrays.asList(fluid.getFluids())));
        }
        return list;
    }
    // endregion

}
