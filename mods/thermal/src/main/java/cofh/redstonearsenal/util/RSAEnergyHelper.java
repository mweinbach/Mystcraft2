package cofh.redstonearsenal.util;

import cofh.lib.transfer.FabricTransfer;
import net.minecraft.world.item.ItemStack;

/**
 * This class contains helper functions related to Redstone Flux, aka the Forge Energy system.
 * <p>
 * Port: Fabric has a single item energy API (Team Reborn Energy, reached through {@link FabricTransfer}), so there is
 * no choice between Redstone Flux and Forge Energy capabilities; {@link #standaloneRedstoneFlux} is kept but has no
 * effect (upstream never read its config option either).
 *
 * @author King Lemming
 */
public class RSAEnergyHelper {

    public static boolean standaloneRedstoneFlux;

    private RSAEnergyHelper() {

    }

    public static boolean hasEnergyHandlerCap(ItemStack item) {

        return !item.isEmpty() && FabricTransfer.hasEnergyStorage(item);
    }

}
