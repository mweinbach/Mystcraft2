/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric implementation of the Forge API shapes Mekanism uses.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.lib.fluids;

import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public final class FluidUtil {

    private FluidUtil() {
    }

    /**
     * The first fluid an item holds, from its Fabric Transfer API storage, in whole millibuckets.
     */
    public static Optional<FluidStack> getFluidContained(@NotNull ItemStack container) {
        if (container.isEmpty()) {
            return Optional.empty();
        }
        Storage<FluidVariant> storage = ContainerItemContext.withConstant(container.copy()).find(FluidStorage.ITEM);
        if (storage == null) {
            return Optional.empty();
        }
        for (StorageView<FluidVariant> view : storage) {
            long millibuckets = view.getAmount() / (FluidConstants.BUCKET / 1000);
            if (!view.isResourceBlank() && millibuckets > 0) {
                FluidVariant fluid = view.getResource();
                return Optional.of(new FluidStack(fluid.getFluid(), (int) Math.min(Integer.MAX_VALUE, millibuckets), fluid.copyNbt()));
            }
        }
        return Optional.empty();
    }
}
