package moze_intel.projecte.capability.managing;

import net.minecraft.core.Direction;
import ports.projecte.inventory.IItemHandler;
import org.jetbrains.annotations.Nullable;

public abstract class SidedItemHandlerResolver implements ICapabilityResolver<IItemHandler> {

	protected abstract ICapabilityResolver<IItemHandler> getResolver(@Nullable Direction side);

	@Nullable
	@Override
	public IItemHandler resolve(@Nullable Direction side) {
		return getResolver(side).resolve(side);
	}
}
