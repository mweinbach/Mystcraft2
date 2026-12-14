/*
 * ProjectE 1.19.2 port - Fabric replacement for the player item handler Forge attaches.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.capability;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ports.projecte.inventory.IItemHandler;
import ports.projecte.inventory.ItemHandlerHelper;
import org.jetbrains.annotations.NotNull;

/**
 * A player's inventory as an item handler, as upstream gets it from the player's item handler capability: main
 * inventory, then armor, then the offhand, the order Forge's combined player wrapper uses. The stacks are the live
 * inventory slots, so changes to an item's data stay on the item the player holds.
 */
public final class PlayerInventoryHandler implements IItemHandler {

    private final Inventory inventory;

    public PlayerInventoryHandler(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public int getSlots() {
        return inventory.getContainerSize();
    }

    @NotNull
    @Override
    public ItemStack getStackInSlot(int slot) {
        return inventory.getItem(slot);
    }

    @NotNull
    @Override
    public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack existing = getStackInSlot(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(existing, stack)) {
                return stack;
            }
            limit -= existing.getCount();
        }
        if (limit <= 0) {
            return stack;
        }
        boolean leftover = stack.getCount() > limit;
        if (!simulate) {
            if (existing.isEmpty()) {
                inventory.setItem(slot, leftover ? ItemHandlerHelper.copyStackWithSize(stack, limit) : stack);
            } else {
                existing.grow(leftover ? limit : stack.getCount());
            }
        }
        return leftover ? ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - limit) : ItemStack.EMPTY;
    }

    @NotNull
    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = getStackInSlot(slot);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int taken = Math.min(amount, existing.getCount());
        ItemStack extracted = ItemHandlerHelper.copyStackWithSize(existing, taken);
        if (!simulate) {
            if (existing.getCount() <= taken) {
                inventory.setItem(slot, ItemStack.EMPTY);
            } else {
                existing.shrink(taken);
            }
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        if (slot >= Inventory.INVENTORY_SIZE && slot < Inventory.SLOT_OFFHAND) {
            return 1;
        }
        return inventory.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return slot >= 0 && slot < getSlots();
    }
}
