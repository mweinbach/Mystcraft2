package moze_intel.projecte.capability;

import net.minecraft.core.Direction;
import ports.projecte.inventory.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by ProjectE's block entities that expose an item handler. The Fabric Transfer API sees it through
 * {@code ItemStorage.SIDED}.
 */
public interface IItemHandlerProvider {

	/**
	 * @param side The side being accessed, or {@code null} for the block entity's whole automation inventory.
	 */
	@Nullable
	IItemHandler getItemHandler(@Nullable Direction side);
}
