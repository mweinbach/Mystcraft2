package cofh.thermal.dynamics.attachment;

import cofh.thermal.dynamics.api.grid.IDuct;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import cofh.lib.transfer.HandlerType;
import cofh.lib.api.INBTSerializable;
import java.util.Optional;

import javax.annotation.Nonnull;

public interface IAttachment extends INBTSerializable<CompoundTag> {

    IDuct<?, ?> duct();

    default Level world() {

        return duct().getHostWorld();
    }

    default BlockPos pos() {

        return duct().getHostPos();
    }

    Direction side();

    void invalidate();

    IAttachment read(CompoundTag nbt);

    // Attachments MUST write their type to the NBT. Reading is optional.
    CompoundTag write(CompoundTag nbt);

    @Override
    default CompoundTag serializeNBT() {

        return write(new CompoundTag());
    }

    @Override
    default void deserializeNBT(CompoundTag nbt) {

        read(nbt);
    }

    default void tick() {

    }

    default ItemStack getItem() {

        return ItemStack.EMPTY;
    }

    default ResourceLocation getTexture() {

        return null;
    }

    /**
     * This allows for the grid's capability to be "wrapped" by an attachment.
     *
     * @param cap        The capability being queried (e.g., ENERGY).
     * @param gridLazOpt The returned handler from the grid (or empty)
     * @return The wrapped capability.
     */
    default <T> Optional<T> wrapGridCapability(@Nonnull HandlerType<T> cap, @Nonnull Optional<T> gridLazOpt) {

        return gridLazOpt;
    }

    /**
     * This allows for a tile's capability to be "wrapped" by an attachment.
     *
     * @param cap       The capability being queried (e.g., ENERGY).
     * @param extLazOpt The returned handler from the tile (or empty)
     * @return The wrapped capability.
     */
    default <T> Optional<T> wrapExternalCapability(@Nonnull HandlerType<T> cap, @Nonnull Optional<T> extLazOpt) {

        return extLazOpt;
    }

}
