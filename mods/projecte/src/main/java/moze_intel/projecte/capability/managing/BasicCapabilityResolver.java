package moze_intel.projecte.capability.managing;

import java.util.function.Supplier;
import net.minecraft.core.Direction;
import ports.projecte.inventory.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Simplified/modified version of Mekanism's BasicCapabilityResolver: one handler for every side, created on first use.
 */
public class BasicCapabilityResolver<CAPABILITY> implements ICapabilityResolver<CAPABILITY> {

	public static ICapabilityResolver<IItemHandler> getBasicItemHandlerResolver(Supplier<? extends IItemHandler> supplier) {
		return new BasicCapabilityResolver<>(supplier);
	}

	public static ICapabilityResolver<IItemHandler> getBasicItemHandlerResolver(IItemHandler handler) {
		return new BasicCapabilityResolver<>(() -> handler);
	}

	private final Supplier<? extends CAPABILITY> supplier;
	@Nullable
	private CAPABILITY cachedCapability;

	protected BasicCapabilityResolver(Supplier<? extends CAPABILITY> supplier) {
		this.supplier = supplier;
	}

	@Override
	public CAPABILITY resolve(@Nullable Direction side) {
		if (cachedCapability == null) {
			cachedCapability = supplier.get();
		}
		return cachedCapability;
	}

	@Override
	public void invalidateAll() {
		cachedCapability = null;
	}
}
