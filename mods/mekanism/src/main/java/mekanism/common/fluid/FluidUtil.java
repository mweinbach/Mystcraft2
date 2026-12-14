/*
 * Mekanism 1.19.2 port - Mekanism-owned replacement for the Forge fluid helper of the same name.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.common.fluid;

import mekanism.common.capabilities.Capabilities;
import mekanism.api.fluid.IFluidHandler;

import mekanism.api.fluid.FluidStack;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import mekanism.api.capabilities.LazyOptional;
import mekanism.api.fluid.IFluidHandler.FluidAction;
import mekanism.api.fluid.IFluidHandlerItem;
import mekanism.api.inventory.ItemHandlerHelper;

public final class FluidUtil {

    private FluidUtil() {
    }

    /**
     * The fluid handler of an item stack: Mekanism's own, or a view of the item's Fabric transfer API storage.
     */
    public static LazyOptional<IFluidHandlerItem> getFluidHandler(ItemStack itemStack) {
        return itemStack.getCapability(Capabilities.FLUID_HANDLER_ITEM);
    }

    public static Optional<FluidStack> getFluidContained(@NotNull ItemStack container) {
        if (container.isEmpty()) {
            return Optional.empty();
        }
        return getFluidHandler(ItemHandlerHelper.copyStackWithSize(container, 1)).map(handler -> handler.drain(Integer.MAX_VALUE, FluidAction.SIMULATE))
              .filter(stack -> !stack.isEmpty());
    }
}
