package cofh.lib.transfer;

import net.minecraft.core.Direction;

import javax.annotation.Nullable;

/**
 * A block entity that exposes CoFH handlers per side. {@link FabricTransfer} registers Fabric API lookups for every
 * block entity that implements it, so other mods see these handlers as Fabric storages.
 */
public interface IHandlerHost {

    @Nullable
    default IItemHandler getItemHandler(@Nullable Direction side) {

        return null;
    }

    @Nullable
    default IFluidHandler getFluidHandler(@Nullable Direction side) {

        return null;
    }

    @Nullable
    default IEnergyStorage getEnergyStorage(@Nullable Direction side) {

        return null;
    }

}
