/*
 * Mekanism 1.19.2 port - Mekanism's own item handler API on Fabric.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package mekanism.api.inventory;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public interface IItemHandlerModifiable extends IItemHandler {

    void setStackInSlot(int slot, @NotNull ItemStack stack);
}
