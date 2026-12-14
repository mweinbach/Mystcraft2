package moze_intel.projecte.gameObjs.items;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * A weapon with its own sweep attack area. Upstream overrode Forge's {@code getSweepHitBox}; on Fabric ProjectE's mixin
 * asks this interface for the box the player's sweep attack hits.
 */
public interface ISweepArea {

	AABB getSweepArea(ItemStack stack, Player player, Entity target);
}
