package moze_intel.projecte.gameObjs.block_entities;

import moze_intel.projecte.capability.IItemHandlerProvider;
import moze_intel.projecte.capability.managing.ICapabilityResolver;
import moze_intel.projecte.gameObjs.registration.impl.BlockEntityTypeRegistryObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;

public abstract class CapabilityEmcBlockEntity extends EmcBlockEntity implements IItemHandlerProvider {

	@Nullable
	protected ICapabilityResolver<IItemHandler> itemHandlerResolver;

	public CapabilityEmcBlockEntity(BlockEntityTypeRegistryObject<? extends CapabilityEmcBlockEntity> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public CapabilityEmcBlockEntity(BlockEntityTypeRegistryObject<? extends CapabilityEmcBlockEntity> type, BlockPos pos, BlockState state,
			@Range(from = 1, to = Long.MAX_VALUE)long maxAmount) {
		super(type, pos, state, maxAmount);
	}

	@Nullable
	@Override
	public IItemHandler getItemHandler(@Nullable Direction side) {
		//Should never be null but just in case
		return itemHandlerResolver == null ? null : itemHandlerResolver.resolve(side);
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (itemHandlerResolver != null) {
			itemHandlerResolver.invalidateAll();
		}
	}
}
