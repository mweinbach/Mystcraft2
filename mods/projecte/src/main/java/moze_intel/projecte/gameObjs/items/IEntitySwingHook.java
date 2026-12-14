package moze_intel.projecte.gameObjs.items;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A held item that acts when its holder attacks an entity. Upstream overrode Forge's {@code onLeftClickEntity}; on Fabric
 * ProjectE's mixin calls this at the start of the player's attack.
 */
public interface IEntitySwingHook {

	/**
	 * @return {@code true} to cancel the attack
	 */
	boolean swingAtEntity(ItemStack stack, Player player, Entity target);
}
