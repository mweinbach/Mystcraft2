package cofh.thermaldynamics.duct.attachments;

import cofh.thermaldynamics.util.vec.Cuboid6;
import net.minecraft.network.FriendlyByteBuf;
import cofh.thermaldynamics.network.PacketTileInfo;
import cofh.lib.util.Utils;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.duct.attachments.filter.IFilterAttachment;
import cofh.thermaldynamics.duct.attachments.filter.IFilterFluid;
import cofh.thermaldynamics.duct.attachments.filter.IFilterItems;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.gui.TDMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import java.util.LinkedList;
import java.util.List;

public abstract class ConnectionBase extends Attachment implements IStuffable, IFilterAttachment {

    public boolean stuffed = false;
    public int type = 0;
    public boolean isValidInput;
    public boolean isPowered = false;
    public ControlMode rsMode = ControlMode.HIGH;
    public FilterLogic filter;

    int prevFlag = -1;

    public ConnectionBase(TileGrid tile, byte side) {

        super(tile, side);
    }

    public ConnectionBase(TileGrid tile, byte side, int type) {

        this(tile, side);
        this.type = type;
        filter = createFilterLogic();
    }

    public abstract void cacheTile(BlockEntity tile);

    public abstract void clearCache();

    public abstract boolean isValidTile(BlockEntity tile);

    public abstract FilterLogic createFilterLogic();

    /**
     * Enables maximum stack size and item routing in the gui
     */
    public abstract boolean isServo();

    /**
     * Enables over-sending in the gui
     */
    public abstract boolean isFilter();

    /**
     * Adds an info tab in the gui
     */
    public String getInfo() {

        return null;
    }

    @Override
    public boolean isNode() {

        return true;
    }

    @Nonnull
    @Override
    public BlockDuct.ConnectionType getNeighborType() {

        return BlockDuct.ConnectionType.DUCT;
    }

    @Override
    public Cuboid6 getCuboid() {

        return TileGrid.subSelection[side].copy();
    }

    @Override
    public void checkSignal() {

        boolean wasPowered = isPowered;
        isPowered = rsMode.isDisabled() || rsMode.getState() == getPowerState();
        if (wasPowered != isPowered) {
            baseTile.callBlockUpdate();
        }
    }

    @Override
    public void onNeighborChange() {

        super.onNeighborChange();

        BlockEntity adjacentTileEntity = baseTile.getAdjacentTileEntity(side);

        clearCache();
        boolean wasValidInput = isValidInput;
        isValidInput = isValidTile(adjacentTileEntity);

        if (isValidInput) {
            cacheTile(adjacentTileEntity);
        }
        boolean wasPowered = isPowered;
        isPowered = rsMode.isDisabled() || rsMode.getState() == getPowerState();
        if (wasPowered != isPowered || isValidInput != wasValidInput) {
            baseTile.callBlockUpdate();
        }
    }

    public boolean canAlterRS() {

        return false;
    }

    public boolean getPowerState() {

        return baseTile.isPowered();
    }

    @Override
    public boolean respondsToSignalum() {

        return true;
    }

    @Override
    public List<ItemStack> getDrops() {

        LinkedList<ItemStack> drops = new LinkedList<>();
        drops.add(getPickBlock());
        return drops;
    }

    public FilterLogic getFilter() {

        if (filter == null) {
            filter = createFilterLogic();
        }
        return filter;
    }

    /* NBT METHODS */
    @Override
    public void readFromNBT(CompoundTag tag) {

        type = tag.getByte("type") % 5;
        filter = createFilterLogic();
        filter.readFromNBT(tag);
    }

    @Override
    public void writeToNBT(CompoundTag tag) {

        tag.putByte("type", (byte) type);

        if (filter != null) {
            filter.writeToNBT(tag);
        }
    }

    /* NETWORK METHODS */
    @Override
    public void addDescriptionToPacket(FriendlyByteBuf packet) {

        packet.writeBoolean(stuffed);
        packet.writeByte(type);
    }

    @Override
    public void getDescriptionFromPacket(FriendlyByteBuf packet) {

        stuffed = packet.readBoolean();
        type = packet.readByte();
    }

    @Override
    public void handleInfoPacket(FriendlyByteBuf payload, boolean isServer, Player player) {

        super.handleInfoPacket(payload, isServer, player);

        byte a = payload.readByte();
        handleInfoPacketType(a, payload, isServer, player);
    }

    public PacketTileInfo getNewPacket(byte type) {

        PacketTileInfo packet = getNewPacket();
        packet.writeByte(type);
        return packet;
    }

    public void handleInfoPacketType(byte a, FriendlyByteBuf payload, boolean isServer, Player player) {

        if (a == NETWORK_ID.RSCONTROL) {
            if (canAlterRS()) {
                setControl(ControlMode.fromOrdinal(payload.readByte()));
            }
        } else if (a == NETWORK_ID.FILTERFLAG) {
            byte aByte = payload.readByte();
            filter.setFlag(aByte >> 1, (aByte & 1) == 1);
            filter.recalc = true;
        } else if (a == NETWORK_ID.FILTERLEVEL) {
            byte b = payload.readByte();
            int c = payload.readShort();
            filter.setLevel(b, c);
            filter.recalc = true;
        }
    }

    public void sendFilterConfigPacketFlag(int flagType, boolean flag) {

        PacketTileInfo packet = getNewPacket(NETWORK_ID.FILTERFLAG);
        packet.writeByte(flagType << 1 | (flag ? 1 : 0));
        packet.sendToServer();
    }

    public void sendFilterConfigPacketLevel(int levelType, int level) {

        PacketTileInfo packet = getNewPacket(NETWORK_ID.FILTERLEVEL);

        packet.writeByte(levelType);
        packet.writeShort(level);

        packet.sendToServer();
    }

    /* GUI METHODS */
    @Override
    public boolean openGui(Player player) {

        if (Utils.isServerWorld(baseTile.world()) && player instanceof ServerPlayer serverPlayer) {
            TDMenus.open(serverPlayer, this);
        }
        return true;
    }

    /** Synced to the menu: 0 is the filter flag byte, 1-4 the filter levels (1.12 sent window properties). */
    @Override
    public int getGuiDataCount() {

        return 1 + FilterLogic.defaultLevels.length;
    }

    @Override
    public int getGuiData(int i) {

        FilterLogic filter = getFilter();
        return i == 0 ? filter.getFlagByte() : filter.getLevel(i - 1);
    }

    @Override
    public void receiveGuiNetworkData(int i, int j) {

        super.receiveGuiNetworkData(i, j);
        if (i == 0) {
            filter.handleFlagByte(j);
        } else {
            filter.setLevel(i - 1, j, false);
        }
    }

    /* IFilterAttachment */
    @Override
    public IFilterItems getItemFilter() {

        return filter;
    }

    @Override
    public IFilterFluid getFluidFilter() {

        return filter;
    }

    /* Portable data (1.12's IPortableData, data type "ConnectionBase") */
    public String getDataType() {

        return "ConnectionBase";
    }

    public void readPortableData(Player player, CompoundTag tag) {

        if (canAlterRS() && tag.contains("RSControl")) {
            setControl(ControlMode.fromOrdinal(tag.getByte("RSControl")));
        }
        filter.readFromNBT(tag);
        onNeighborChange();
    }

    public void writePortableData(Player player, CompoundTag tag) {

        if (canAlterRS()) {
            tag.putByte("RSControl", (byte) rsMode.ordinal());
        }
        filter.writeToNBT(tag);
    }

    /* IStuffable */
    @Override
    public void stuffItem(ItemStack item) {

    }

    @Override
    public boolean canStuff() {

        return false;
    }

    @Override
    public boolean isStuffed() {

        return false;
    }

    /* Redstone control (1.12's IRedstoneControl) */
    public void setPowered(boolean isPowered) {

        this.isPowered = isPowered;
    }

    public boolean isPowered() {

        return isPowered;
    }

    public boolean setControl(ControlMode control) {

        if (!canAlterRS()) {
            return false;
        }
        rsMode = control;
        if (Utils.isClientWorld(baseTile.world())) {
            PacketTileInfo packet = getNewPacket(NETWORK_ID.RSCONTROL);
            packet.writeByte(rsMode.ordinal());
            packet.sendToServer();
        } else {
            onNeighborChange();
        }
        return true;
    }

    public ControlMode getControl() {

        return rsMode;
    }

    /* NETWORK ID CLASS */
    public static class NETWORK_ID {

        public final static byte GUI = 0;
        public final static byte RSCONTROL = 1;
        public final static byte FILTERFLAG = 2;
        public final static byte FILTERLEVEL = 3;

    }

}
