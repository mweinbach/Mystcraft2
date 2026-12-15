package cofh.thermalexpansion.block.storage;

import cofh.lib.client.model.ModelProperty;
import cofh.lib.fluid.FluidStack;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * Model data of the Thermal Expansion 1.12 storage blocks (Portable Tank, Cache), read by their legacy models.
 */
public final class StorageModelProps {

    public record TankState(FluidStack fluid, int capacity, boolean output, boolean lock, boolean creative) {

    }

    public record CacheState(Direction facing, int meter, boolean creative) {

    }

    public static final ModelProperty<TankState> TANK = new ModelProperty<>();
    public static final ModelProperty<CacheState> CACHE = new ModelProperty<>();

    private StorageModelProps() {

    }

}
