package cofh.thermalexpansion.gui.container.storage;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.core.network.packet.server.SecurityPacket;
import cofh.lib.api.control.ISecurable;
import cofh.lib.inventory.container.slot.SlotFalseCopy;
import cofh.lib.inventory.container.slot.SlotLocked;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.thermalexpansion.block.Levels;
import cofh.thermalexpansion.block.storage.StorageHelper;
import cofh.thermalexpansion.init.TEStorageItems;
import cofh.thermalexpansion.item.ItemSatchel;
import cofh.thermalexpansion.item.SatchelFilter;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Thermal Expansion 1.12's {@code ContainerSatchelFilter}: the satchel's filter as ghost slots (3, 6, 9, 12 or 15 by
 * level, in up to three rows centred left of the buttons) and the player inventory. The four flag buttons are menu
 * buttons 0-3 (whitelist, tags, damage, NBT), sent with vanilla's container button packet.
 */
public class ContainerSatchelFilter extends ContainerCoFH implements ISecurable {

    public final ItemStack filterStack;
    public final SatchelFilter filter;
    public final int filterIndex;
    public SlotLocked lockedSlot;
    protected int lockSlot;

    public ContainerSatchelFilter(int windowId, Inventory inv, Player player) {

        this(windowId, inv, player, inv.selected);
    }

    /** {@code slot}: the hotbar slot holding the satchel (sent to the client when the menu opens). */
    public ContainerSatchelFilter(int windowId, Inventory inv, Player player, int slot) {

        super(TEStorageItems.SATCHEL_FILTER_CONTAINER.get(), windowId, inv, player);
        allowSwap = false;
        lockSlot = slot;
        filterStack = inv.getItem(slot);
        filter = new SatchelFilter(filterStack, ItemSatchel.getFilterSize(filterStack));
        filterIndex = MathHelper.clamp(Levels.getLevel(filterStack), 0, 4);
        int rows = MathHelper.clamp(filterIndex + 1, 1, 3);
        int slots = ItemSatchel.getFilterSize(filterStack);
        int rowSize = slots / rows;
        int xOffset = 62 - 9 * rowSize;
        int yOffset = 44 - 9 * rows;
        for (int i = 0; i < slots; i++) {
            addSlot(new SlotFalseCopy(filter, i, xOffset + i % rowSize * 18, yOffset + i / rowSize * 18) {

                @Override
                public boolean mayPlace(ItemStack stack) {

                    return StorageHelper.canStore(stack);
                }
            });
        }
        bindPlayerInventory(inv);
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

    public boolean getFlag(int flag) {

        return filter.getFlag(flag);
    }

    /** Menu buttons 0-3 toggle the filter flags (1.12 sent a filter packet). */
    @Override
    public boolean clickMenuButton(Player player, int id) {

        if (id < 0 || id > 3) {
            return false;
        }
        filter.setFlag(id, !filter.getFlag(id));
        return true;
    }

    @Override
    protected int getMergeableSlotCount() {

        return 0;
    }

    @Override
    protected boolean supportsShiftClick(Player player, int index) {

        return false;
    }

    @Override
    public boolean stillValid(Player player) {

        return player.getInventory().getItem(lockSlot) == filterStack;
    }

    @Override
    public void removed(Player player) {

        filter.save();
        super.removed(player);
    }

    // region ISecurable
    @Override
    public AccessMode getAccess() {

        return SecurityHelper.getAccess(filterStack);
    }

    @Override
    public GameProfile getOwner() {

        return SecurityHelper.getOwner(filterStack);
    }

    @Override
    public void setAccess(AccessMode access) {

        SecurityHelper.setAccess(filterStack, access);
        if (player.level.isClientSide) {
            SecurityPacket.sendToServer(access);
        }
    }

    @Override
    public boolean setOwner(GameProfile profile) {

        return false;
    }
    // endregion

}
