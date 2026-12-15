package cofh.thermalexpansion.gui.container.storage;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.core.network.packet.server.SecurityPacket;
import cofh.lib.api.control.ISecurable;
import cofh.lib.inventory.container.slot.SlotLocked;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.block.storage.StorageHelper;
import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemSatchel;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Thermal Expansion 1.12's {@code ContainerSatchel}: the satchel's slots in CoFH Core's storage layout (one slot for
 * the Void and Creative satchels, one row of 9 for the Basic satchel, rows of 9 to 14 above), the player inventory
 * with the satchel's hotbar slot locked, and the satchel's security for the security panel. Changes are written back
 * onto the held satchel at once.
 */
public class ContainerSatchel extends ContainerCoFH implements ISecurable {

    public final ItemStack containerStack;
    public final int storageIndex;
    public final int rowSize;
    public final boolean isCreative;
    public final boolean isVoid;
    protected final SimpleContainer inventory;
    public SlotLocked lockedSlot;
    protected int lockSlot;

    public ContainerSatchel(int windowId, Inventory inv, Player player) {

        this(windowId, inv, player, inv.selected);
    }

    /** {@code slot}: the hotbar slot holding the satchel (sent to the client when the menu opens). */
    public ContainerSatchel(int windowId, Inventory inv, Player player, int slot) {

        super(TEStorageItems.SATCHEL_CONTAINER.get(), windowId, inv, player);
        allowSwap = false;
        lockSlot = slot;
        containerStack = inv.getItem(slot);
        isCreative = ItemSatchel.isCreative(containerStack);
        isVoid = ItemSatchel.isVoid(containerStack);
        storageIndex = ItemSatchel.getStorageIndex(containerStack);
        NonNullList<ItemStack> items = ItemSatchel.readInventory(containerStack);
        inventory = new SimpleContainer(items.size()) {

            @Override
            public void setChanged() {

                super.setChanged();
                save();
            }
        };
        for (int i = 0; i < items.size(); i++) {
            inventory.setItem(i, items.get(i));
        }
        int rows = MathHelper.clamp(storageIndex, 2, 9);
        int yOffset = 17;
        switch (storageIndex) {
            case 0 -> {
                rowSize = 1;
                addSlot(isVoid ? new VoidSlot(inventory, 0, 80, 26) : new CreativeSlot(inventory, 0, 80, 26));
            }
            case 1 -> {
                rowSize = 9;
                for (int i = 0; i < 9; i++) {
                    addSlot(new StorageSlot(inventory, i, 8 + i * 18, yOffset + 9));
                }
            }
            default -> {
                rowSize = MathHelper.clamp(storageIndex, 9, 14);
                for (int i = 0; i < rowSize * rows && i < items.size(); i++) {
                    addSlot(new StorageSlot(inventory, i, 8 + i % rowSize * 18, yOffset + i / rowSize * 18));
                }
            }
        }
        bindPlayerInventory(inv);
    }

    protected void save() {

        NonNullList<ItemStack> items = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, inventory.getItem(i));
        }
        ItemSatchel.writeInventory(containerStack, items);
    }

    @Override
    protected void bindPlayerInventory(Inventory inventory) {

        int xOffset = getPlayerInventoryHorizontalOffset();
        int yOffset = getPlayerInventoryVerticalOffset();
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                addSlot(new Slot(inventory, j + i * 9 + 9, xOffset + j * 18, yOffset + i * 18));
            }
        }
        for (int i = 0; i < 9; ++i) {
            if (i == lockSlot) {
                lockedSlot = new SlotLocked(inventory, i, xOffset + i * 18, yOffset + 58);
                addSlot(lockedSlot);
            } else {
                addSlot(new Slot(inventory, i, xOffset + i * 18, yOffset + 58));
            }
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

        return slots.size() - 36;
    }

    @Override
    public boolean stillValid(Player player) {

        return player.getInventory().getItem(lockSlot) == containerStack;
    }

    @Override
    public void removed(Player player) {

        save();
        super.removed(player);
    }

    // region ISecurable
    @Override
    public AccessMode getAccess() {

        return SecurityHelper.getAccess(containerStack);
    }

    @Override
    public GameProfile getOwner() {

        return SecurityHelper.getOwner(containerStack);
    }

    @Override
    public void setAccess(AccessMode access) {

        SecurityHelper.setAccess(containerStack, access);
        if (player.level.isClientSide) {
            SecurityPacket.sendToServer(access);
        }
    }

    @Override
    public boolean setOwner(GameProfile profile) {

        return false;
    }
    // endregion

    /** 1.12 {@code SlotValidated}: no items that hold inventories. */
    public static class StorageSlot extends Slot {

        public StorageSlot(SimpleContainer container, int index, int x, int y) {

            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {

            return StorageHelper.canStore(stack);
        }

    }

    /** 1.12 {@code SlotSatchelVoid}: whatever is put in disappears. */
    public static class VoidSlot extends Slot {

        public VoidSlot(SimpleContainer container, int index, int x, int y) {

            super(container, index, x, y);
        }

        @Override
        public void set(ItemStack stack) {

        }

        @Override
        public ItemStack safeInsert(ItemStack stack, int amount) {

            stack.shrink(Math.min(amount, stack.getCount()));
            return stack;
        }

    }

    /** 1.12 {@code SlotSatchelCreative}: the item put in becomes a full stack that is copied, never taken. */
    public static class CreativeSlot extends Slot {

        public CreativeSlot(SimpleContainer container, int index, int x, int y) {

            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {

            return StorageHelper.canStore(stack);
        }

        @Override
        public void set(ItemStack stack) {

            if (stack.isEmpty()) {
                return;
            }
            ItemStack copy = stack.copy();
            copy.setCount(copy.getMaxStackSize());
            container.setItem(getContainerSlot(), copy);
            setChanged();
        }

        @Override
        public ItemStack safeInsert(ItemStack stack, int amount) {

            if (!stack.isEmpty() && mayPlace(stack)) {
                set(stack);
            }
            return stack;
        }

        @Override
        public ItemStack remove(int amount) {

            return container.getItem(getContainerSlot()).copy();
        }

    }

}
