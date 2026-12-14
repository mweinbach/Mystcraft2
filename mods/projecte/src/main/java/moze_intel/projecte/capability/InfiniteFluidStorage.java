package moze_intel.projecte.capability;

import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * An endless tank of one fluid, as the Evertide Amulet offers water: it gives any amount of the fluid and voids any
 * amount of a fluid in the same tag. Nothing it holds changes, so transactions need no snapshots.
 */
public final class InfiniteFluidStorage implements Storage<FluidVariant>, StorageView<FluidVariant> {

	private final FluidVariant fluid;
	private final TagKey<Fluid> accepted;

	public InfiniteFluidStorage(Fluid fluid, TagKey<Fluid> accepted) {
		this.fluid = FluidVariant.of(fluid);
		this.accepted = accepted;
	}

	public static InfiniteFluidStorage water() {
		return new InfiniteFluidStorage(Fluids.WATER, FluidTags.WATER);
	}

	private boolean accepts(FluidVariant resource) {
		return !resource.isBlank() && resource.getFluid().is(accepted);
	}

	@Override
	public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(resource, maxAmount);
		return accepts(resource) ? maxAmount : 0;
	}

	@Override
	public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(resource, maxAmount);
		return accepts(resource) ? maxAmount : 0;
	}

	@Override
	public Iterator<StorageView<FluidVariant>> iterator() {
		return List.<StorageView<FluidVariant>>of(this).iterator();
	}

	@Override
	public boolean isResourceBlank() {
		return false;
	}

	@Override
	public FluidVariant getResource() {
		return fluid;
	}

	@Override
	public long getAmount() {
		return Long.MAX_VALUE;
	}

	@Override
	public long getCapacity() {
		return Long.MAX_VALUE;
	}
}
