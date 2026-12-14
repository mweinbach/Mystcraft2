package cofh.thermaldynamics.gui.container;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/**
 * Base of the attachment menus (1.12's {@code ContainerAttachmentBase}). The attachment is found on the client from
 * the duct position and side written into the screen-opening data. The attachment's GUI values
 * ({@link Attachment#getGuiData}) are kept in sync through data slots, as 1.12 sent window properties.
 */
public abstract class ContainerAttachmentBase extends ContainerCoFH {

    @Nullable
    protected final Attachment baseTile;
    private int dataSlotCount;

    protected ContainerAttachmentBase(MenuType<?> type, int windowId, Inventory inventory, @Nullable Attachment attachment) {

        super(type, windowId, inventory, inventory.player);
        this.baseTile = attachment;
    }

    /**
     * Writes the attachment's location, read back on the client by {@link #readAttachment}.
     */
    public static void writeAttachment(FriendlyByteBuf buffer, Attachment attachment) {

        buffer.writeBlockPos(attachment.baseTile.getBlockPos());
        buffer.writeByte(attachment.side);
    }

    @Nullable
    public static Attachment readAttachment(@Nullable Level level, FriendlyByteBuf buffer) {

        BlockPos pos = buffer.readBlockPos();
        int side = buffer.readByte();
        if (level == null || side < 0 || side >= 6) {
            return null;
        }
        BlockEntity tile = level.getBlockEntity(pos);
        return tile instanceof TileGrid grid ? grid.getAttachment(side) : null;
    }

    /**
     * Adds one data slot per {@link Attachment#getGuiDataCount() GUI value}; the server reads the attachment, the client
     * hands received values to {@link Attachment#receiveGuiNetworkData}.
     */
    protected void addAttachmentDataSlots(int count) {

        for (int i = 0; i < count; ++i) {
            final int index = i;
            addDataSlot(new DataSlot() {

                private int value;

                @Override
                public int get() {

                    return baseTile == null ? value : baseTile.getGuiData(index);
                }

                @Override
                public void set(int newValue) {

                    value = newValue;
                    if (baseTile != null) {
                        baseTile.receiveGuiNetworkData(index, newValue);
                    }
                }
            });
        }
        dataSlotCount += count;
    }

    @Nullable
    public Attachment getAttachment() {

        return baseTile;
    }

    /**
     * Number of synced attachment values (data slots).
     */
    public int getDataSlotCount() {

        return dataSlotCount;
    }

    @Override
    public boolean stillValid(Player player) {

        if (baseTile == null) {
            return false;
        }
        TileGrid tile = baseTile.baseTile;
        return !tile.isRemoved() && tile.getAttachment(baseTile.side) == baseTile && baseTile.isUseable(player);
    }

}
