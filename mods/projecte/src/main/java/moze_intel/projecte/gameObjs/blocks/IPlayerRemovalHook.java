package moze_intel.projecte.gameObjs.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * A block that decides how a player removes it. Upstream overrode Forge's {@code onDestroyedByPlayer}; on Fabric ProjectE's
 * mixins call this on both sides in place of vanilla's {@code playerWillDestroy} and block removal.
 */
public interface IPlayerRemovalHook {

	/**
	 * Forge's default: run {@code playerWillDestroy}, then replace the block with the fluid left at its position.
	 *
	 * @return whether the block was removed
	 */
	default boolean removedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
		state.getBlock().playerWillDestroy(level, pos, state, player);
		return level.setBlock(pos, fluid.createLegacyBlock(), level.isClientSide ? Block.UPDATE_ALL_IMMEDIATE : Block.UPDATE_ALL);
	}
}
