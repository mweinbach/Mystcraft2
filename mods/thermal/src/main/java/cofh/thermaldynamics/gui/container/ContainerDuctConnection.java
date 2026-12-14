package cofh.thermaldynamics.gui.container;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.attachments.ConnectionBase;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.gui.TDContainers;
import cofh.thermaldynamics.gui.slot.SlotFilter;
import cofh.thermaldynamics.gui.slot.SlotFilterFluid;
import cofh.lib.inventory.container.slot.SlotFalseCopy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu of servos, filters and retrievers (1.12's {@code ContainerDuctConnection}): the player inventory followed by a
 * grid of filter ghost slots sized by the attachment tier. Filter flags and levels are synced as data slots.
 */
public class ContainerDuctConnection extends ContainerAttachmentBase {

    @Nullable
    public final ConnectionBase connection;
    @Nullable
    public final FilterLogic filter;
    public final List<Slot> filterSlots = new ArrayList<>();
    public final int gridWidth;
    public final int gridHeight;
    public final int gridX0;
    public final int gridY0;

    /**
     * Server side.
     */
    public ContainerDuctConnection(int windowId, Inventory inventory, ConnectionBase connection) {

        this(windowId, inventory, connection, connection.getFilter().getFilterStacks().length, connection.getFilter().filterStackGridWidth(), connection.getGuiDataCount());
    }

    private ContainerDuctConnection(int windowId, Inventory inventory, @Nullable ConnectionBase connection, int filterSize, int gridWidth, int dataCount) {

        super(TDContainers.DUCT_CONNECTION, windowId, inventory, connection);
        this.connection = connection;
        this.filter = connection == null ? null : connection.getFilter();
        this.allowSwap = false;

        /* Player Inventory */
        bindPlayerInventory(inventory);

        this.gridWidth = Math.max(1, gridWidth);
        this.gridHeight = filterSize / this.gridWidth;
        this.gridX0 = 89 - this.gridWidth * 9;

        this.gridY0 = switch (gridHeight) {
            case 1 -> 38;
            case 2 -> 29;
            default -> 20;
        };
        SimpleContainer placeholder = filter == null ? new SimpleContainer(filterSize) : null;
        for (int i = 0; i < gridHeight; ++i) {
            for (int j = 0; j < this.gridWidth; ++j) {
                int index = j + i * this.gridWidth;
                int x = gridX0 + j * 18;
                int y = gridY0 + i * 18;
                Slot slot;
                if (filter == null) {
                    // The attachment is missing on the client: keep the slot layout the server sends.
                    slot = new SlotFalseCopy(placeholder, index, x, y);
                } else if (filter.isItem()) {
                    slot = new SlotFilter(filter, connection.baseTile, index, x, y);
                } else {
                    slot = new SlotFilterFluid(filter, connection.baseTile, index, x, y);
                }
                filterSlots.add(addSlot(slot));
            }
        }
        addAttachmentDataSlots(dataCount);
    }

    /**
     * Client side: the menu for the attachment named by {@link #writeOpeningData}.
     */
    public static ContainerDuctConnection fromNetwork(int windowId, Inventory inventory, FriendlyByteBuf buffer) {

        Attachment attachment = readAttachment(inventory.player.level, buffer);
        int filterSize = buffer.readVarInt();
        int gridWidth = buffer.readVarInt();
        int dataCount = buffer.readVarInt();

        ConnectionBase connection = null;
        if (attachment instanceof ConnectionBase base && base.getFilter().getFilterStacks().length == filterSize && base.getFilter().filterStackGridWidth() == gridWidth && base.getGuiDataCount() == dataCount) {
            connection = base;
        }
        return new ContainerDuctConnection(windowId, inventory, connection, filterSize, gridWidth, dataCount);
    }

    public static void writeOpeningData(FriendlyByteBuf buffer, ConnectionBase connection) {

        writeAttachment(buffer, connection);
        FilterLogic filter = connection.getFilter();
        buffer.writeVarInt(filter.getFilterStacks().length);
        buffer.writeVarInt(filter.filterStackGridWidth());
        buffer.writeVarInt(connection.getGuiDataCount());
    }

    @Override
    protected int getPlayerInventoryVerticalOffset() {

        return 123;
    }

    @Override
    protected int getMergeableSlotCount() {

        return filterSlots.size();
    }

    /**
     * As 1.12: shift-clicking a player stack copies it into the first empty filter slot unless an equal item (ignoring
     * NBT) is already set; shift-clicking a filter slot clears it.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {

        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);

        int invFull = 36;
        int invTile = invFull + filterSlots.size();

        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            if (index < invFull) {
                Slot target = null;
                for (int i = invFull; i < invTile; ++i) {
                    Slot filterSlot = slots.get(i);
                    if (!filterSlot.hasItem()) {
                        if (target == null) {
                            target = filterSlot;
                        }
                    } else if (ItemStack.isSame(filterSlot.getItem(), stack)) {
                        return ItemStack.EMPTY;
                    }
                }
                if (target != null) {
                    target.set(stack.copy());
                }
                return ItemStack.EMPTY;
            } else {
                slot.set(ItemStack.EMPTY);
                slot.setChanged();
            }
        }
        return ItemStack.EMPTY;
    }

}
