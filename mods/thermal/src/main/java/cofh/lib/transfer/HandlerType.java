package cofh.lib.transfer;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Names one kind of CoFH handler. Fabric replacement for Forge's {@code Capability} keys where code passes a handler
 * kind around and wraps the handler it finds.
 */
public final class HandlerType<T> {

    public static final HandlerType<IItemHandler> ITEM = new HandlerType<>("item");
    public static final HandlerType<IFluidHandler> FLUID = new HandlerType<>("fluid");
    public static final HandlerType<IEnergyStorage> ENERGY = new HandlerType<>("energy");

    private final String name;

    private HandlerType(String name) {

        this.name = name;
    }

    /**
     * The handler a block entity exposes on a side, from CoFH hosts and any Fabric storage.
     */
    @SuppressWarnings ("unchecked")
    public Optional<T> find(@Nullable BlockEntity tile, @Nullable Direction side) {

        Object handler;
        if (this == ITEM) {
            handler = FabricTransfer.getItemHandler(tile, side);
        } else if (this == FLUID) {
            handler = FabricTransfer.getFluidHandler(tile, side);
        } else {
            handler = FabricTransfer.getEnergyStorage(tile, side);
        }
        return Optional.ofNullable((T) handler);
    }

    @SuppressWarnings ("unchecked")
    public static <T> Optional<T> cast(Optional<?> handler) {

        return (Optional<T>) handler;
    }

    @Override
    public String toString() {

        return name;
    }

}
