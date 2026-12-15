package cofh.thermalexpansion.block.storage;

import cofh.lib.api.item.IInventoryContainerItem;
import cofh.thermalexpansion.item.ItemSatchel;
import net.minecraft.world.item.ItemStack;

/**
 * Shared rules of the Thermal Expansion 1.12 storage.
 */
public final class StorageHelper {

    private StorageHelper() {

    }

    /**
     * 1.12 {@code ContainerStrongbox/ContainerSatchel#isItemValid}: no item that itself holds an inventory (1.12
     * {@code IInventoryContainerItem} with a size above 0: Caches, Strongboxes, Satchels and their modern
     * equivalents).
     */
    public static boolean canStore(ItemStack stack) {

        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof ItemBlockCache || stack.getItem() instanceof ItemBlockStrongbox || stack.getItem() instanceof ItemSatchel) {
            return false;
        }
        return !(stack.getItem() instanceof IInventoryContainerItem container) || container.getContainerSlots(stack) <= 0;
    }

}
