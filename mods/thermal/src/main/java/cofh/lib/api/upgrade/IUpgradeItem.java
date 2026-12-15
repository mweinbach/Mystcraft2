package cofh.lib.api.upgrade;

import net.minecraft.world.item.ItemStack;

/**
 * Thermal Foundation 1.12's {@code IUpgradeItem}: an Upgrade or Conversion Kit.
 */
public interface IUpgradeItem {

    UpgradeType getUpgradeType(ItemStack stack);

    /** Level the kit raises a block to (1 Hardened .. 4 Resonant; creative kits report 4). */
    int getUpgradeLevel(ItemStack stack);

}
