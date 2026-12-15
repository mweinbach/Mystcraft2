package cofh.thermalexpansion.util.managers.dynamo;

import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IEnergyStorage;
import cofh.thermal.lib.util.managers.SingleItemFuelManager;
import cofh.thermal.lib.util.recipes.internal.IDynamoFuel;
import cofh.thermalexpansion.init.TEDynamos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Thermal Expansion 1.12's {@code EnervationManager} on modern recipes ({@code thermalexpansion:enervation_fuel}):
 * items worth a fixed amount of RF (default 64,000), plus any item that stores Redstone Flux, which the dynamo drains
 * (1.12 {@code IEnergyContainerItem}; here any item with a Team Reborn Energy storage).
 */
public class EnervationFuelManager extends SingleItemFuelManager {

    private static final EnervationFuelManager INSTANCE = new EnervationFuelManager();
    public static final int DEFAULT_ENERGY = 64000;

    public static EnervationFuelManager instance() {

        return INSTANCE;
    }

    private EnervationFuelManager() {

        super(DEFAULT_ENERGY);
    }

    public int getEnergy(ItemStack stack) {

        IDynamoFuel fuel = getFuel(stack);
        return fuel != null ? fuel.getEnergy() : 0;
    }

    /** An item that holds Redstone Flux the dynamo can extract. */
    public static boolean isEnergyContainer(ItemStack stack) {

        if (stack.isEmpty()) {
            return false;
        }
        IEnergyStorage storage = FabricTransfer.getEnergyStorage(stack, null);
        return storage != null && storage.canExtract();
    }

    /** 1.12 {@code isItemValidForSlot}: a fuel item or an energy container. */
    public boolean validInput(ItemStack stack) {

        return validFuel(stack) || isEnergyContainer(stack);
    }

    // region IManager
    @Override
    public void refresh(RecipeManager recipeManager) {

        clear();
        for (var fuel : recipeManager.getAllRecipesFor(TEDynamos.ENERVATION_FUEL)) {
            addFuel(fuel);
        }
    }
    // endregion
}
