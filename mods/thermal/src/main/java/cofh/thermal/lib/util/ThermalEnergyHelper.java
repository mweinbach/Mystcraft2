package cofh.thermal.lib.util;

import cofh.lib.transfer.FabricTransfer;
import net.minecraft.world.item.ItemStack;

/**
 * This class contains helper functions related to Redstone Flux. On Fabric, Redstone Flux is Team Reborn Energy.
 *
 * @author King Lemming
 */
public class ThermalEnergyHelper {

    private ThermalEnergyHelper() {

    }

    public static boolean hasEnergyHandlerCap(ItemStack item) {

        return FabricTransfer.hasEnergyStorage(item);
    }

}
