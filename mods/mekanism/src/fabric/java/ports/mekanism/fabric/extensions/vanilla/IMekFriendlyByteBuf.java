/*
 * Mekanism 1.19.2 port - Fabric support code for Mekanism.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric.extensions.vanilla;

import net.minecraft.network.FriendlyByteBuf;
import mekanism.api.fluid.FluidStack;

/**
 * Methods Forge adds to {@link FriendlyByteBuf}, injected into it on Fabric.
 */
public interface IMekFriendlyByteBuf {

    private FriendlyByteBuf self() {
        return (FriendlyByteBuf) this;
    }

    default void writeFluidStack(FluidStack stack) {
        stack.writeToPacket(self());
    }

    default FluidStack readFluidStack() {
        return FluidStack.readFromPacket(self());
    }
}
