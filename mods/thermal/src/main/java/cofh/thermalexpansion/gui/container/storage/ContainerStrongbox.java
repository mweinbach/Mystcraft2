package cofh.thermalexpansion.gui.container.storage;

import cofh.core.inventory.container.TileCoFHContainer;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalexpansion.block.storage.StorageHelper;
import cofh.thermalexpansion.block.storage.TileStrongbox;
import cofh.thermalexpansion.init.TEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Thermal Expansion 1.12's {@code ContainerStrongbox}: the box's slots in rows of 9 to 14 (CoFH Core's storage layout:
 * row size clamp(index, 9, 14), rows clamp(index, 2, 9)), the player inventory below, and the lid open while it is in
 * use.
 */
public class ContainerStrongbox extends TileCoFHContainer {

    public final TileStrongbox tile;
    public final int storageIndex;
    public final int rowSize;
    public final int rows;

    public ContainerStrongbox(int windowId, Level world, BlockPos pos, Inventory inventory, Player player) {

        super(TEStorage.STRONGBOX_CONTAINER.get(), windowId, world, pos, inventory, player);
        tile = (TileStrongbox) world.getBlockEntity(pos);
        storageIndex = tile.getStorageIndex();
        rows = MathHelper.clamp(storageIndex, 2, 9);
        int size = tile.getContainerSize();
        Container inv = tile.getContainer();
        if (storageIndex == 0) {
            rowSize = 1;
            addSlot(new StorageSlot(inv, 0, 80, 26));
        } else {
            rowSize = MathHelper.clamp(storageIndex, 9, 14);
            for (int i = 0; i < size; i++) {
                addSlot(new StorageSlot(inv, i, 8 + i % rowSize * 18, 17 + i / rowSize * 18));
            }
        }
        bindPlayerInventory(inventory);
        if (!world.isClientSide) {
            tile.openInventory(player);
        }
    }

    @Override
    protected int getPlayerInventoryVerticalOffset() {

        return 30 + 18 * MathHelper.clamp(storageIndex, 2, 9);
    }

    @Override
    protected int getPlayerInventoryHorizontalOffset() {

        return 8 + 9 * (MathHelper.clamp(storageIndex, 9, 14) - 9);
    }

    @Override
    protected int getMergeableSlotCount() {

        return tile.getContainerSize();
    }

    @Override
    public boolean stillValid(Player player) {

        return super.stillValid(player) && tile.canPlayerChange(player);
    }

    @Override
    public void removed(Player player) {

        super.removed(player);
        if (!player.level.isClientSide) {
            tile.closeInventory(player);
        }
    }

    /** 1.12 {@code SlotValidated}: no items that hold inventories. */
    public static class StorageSlot extends Slot {

        public StorageSlot(Container container, int index, int x, int y) {

            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {

            return StorageHelper.canStore(stack);
        }

    }

}
