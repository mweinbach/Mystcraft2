package moze_intel.projecte.gameObjs.items;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Lets an item refuse enchantments. Upstream overrode Forge's {@code canApplyAtEnchantingTable} and
 * {@code isBookEnchantable}; on Fabric ProjectE's mixins ask this interface from the enchanting table, from
 * {@link Enchantment#canEnchant(ItemStack)} and from the anvil. The names differ from Forge's so they never meet another
 * mod's Forge-shaped default methods on {@code Item}.
 */
public interface IEnchantmentRules {

	/**
	 * @return whether the enchanting table (and {@link Enchantment#canEnchant(ItemStack)}) may apply the enchantment
	 */
	boolean allowsTableEnchantment(ItemStack stack, Enchantment enchantment);

	/**
	 * @return whether an anvil may apply this enchanted book
	 */
	boolean allowsBookEnchantment(ItemStack stack, ItemStack book);
}
