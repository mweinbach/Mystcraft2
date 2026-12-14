package cofh.lib.api.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Enchanting-table check for CoFH enchantments, read by {@code cofh.core.mixin.EnchantmentHelperMixin}.
 */
public interface IEnchantmentHooks {

    default boolean canApplyAtEnchantingTable(ItemStack stack) {

        return IItemHooks.itemCanApplyAtEnchantingTable(stack, (Enchantment) this);
    }

    /**
     * Whether the enchanting table may offer this enchantment for books.
     */
    default boolean isAllowedOnBooks() {

        return true;
    }

}
