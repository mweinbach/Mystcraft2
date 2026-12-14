package moze_intel.projecte.gameObjs.items;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A held item that may take over breaking a block. Upstream overrode Forge's {@code onBlockStartBreak}; on Fabric ProjectE's
 * mixins ask this interface on both sides before the block in front of the player is broken.
 */
public interface IBlockBreakHook {

	/**
	 * @return {@code true} if the item handled the block and it must not be broken
	 */
	boolean interceptBlockBreak(ItemStack stack, BlockPos pos, Player player);
}
