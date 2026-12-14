/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - slot-indexed inventories for ProjectE menus and block entities, bridged to the Fabric Transfer API by FabricTransfer.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.inventory;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public interface IItemHandlerModifiable extends IItemHandler {

    void setStackInSlot(int slot, @NotNull ItemStack stack);
}
