package moze_intel.projecte.capability.managing;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves one kind of handler a block entity offers, per side.
 */
public interface ICapabilityResolver<CAPABILITY> {

	@Nullable
	CAPABILITY resolve(@Nullable Direction side);

	/**
	 * Drops any cached handlers, so the next {@link #resolve} creates fresh ones.
	 */
	void invalidateAll();
}
