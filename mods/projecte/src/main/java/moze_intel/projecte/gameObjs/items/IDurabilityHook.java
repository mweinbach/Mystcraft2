package moze_intel.projecte.gameObjs.items;

import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Lets an item change the durability damage it takes. Upstream overrode Forge's {@code damageItem}; on Fabric ProjectE's
 * mixin asks this interface whenever a stack is hurt by an entity's use.
 */
public interface IDurabilityHook {

	/**
	 * @return the damage the stack takes instead of {@code amount}
	 */
	<T extends LivingEntity> int adjustDurabilityDamage(ItemStack stack, int amount, T entity, Consumer<T> onBroken);
}
