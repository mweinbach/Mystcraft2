package cofh.thermaldynamics.duct.attachments.relay;

import cofh.lib.util.Utils;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.DuctUnitStructural;
import cofh.thermaldynamics.duct.GridStructural;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.init.TDItems;
import cofh.thermaldynamics.network.PacketTileInfo;
import cofh.thermaldynamics.util.vec.Cuboid6;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedList;
import java.util.List;

/**
 * Redstone Relay: carries redstone signals through a duct network on sixteen colour channels. Ported from Thermal
 * Dynamics 1.12; the menu is opened through {@link RelayMenus}.
 */
public class Relay extends Attachment {

    public final DuctUnitStructural structureUnit;
    public byte type = 0;
    public int powerLevel;
    public byte color;
    public byte invert = 0;
    public byte threshold = 0;

    public Relay(TileGrid tile, byte side) {

        super(tile, side);
        structureUnit = tile.getDuct(DuctToken.STRUCTURAL);
    }

    public Relay(TileGrid tile, byte side, int type) {

        super(tile, side);
        this.type = (byte) type;
        structureUnit = tile.getDuct(DuctToken.STRUCTURAL);
    }

    public static boolean isBlockDuct(Block block) {

        return block instanceof BlockDuct;
    }

    @Override
    public String getName() {

        return "item.thermaldynamics.relay";
    }

    @Override
    public ResourceLocation getId() {

        return AttachmentRegistry.RELAY;
    }

    @Override
    public Cuboid6 getCuboid() {

        return TileGrid.subSelection[side].copy();
    }

    @Override
    public boolean canSend() {

        return true;
    }

    @Nonnull
    @Override
    public BlockDuct.ConnectionType getNeighborType() {

        return BlockDuct.ConnectionType.DUCT;
    }

    @Override
    public boolean isNode() {

        return true;
    }

    @Override
    public ItemStack getPickBlock() {

        return TDItems.itemRelay == null ? ItemStack.EMPTY : new ItemStack(TDItems.itemRelay);
    }

    @Override
    public List<ItemStack> getDrops() {

        LinkedList<ItemStack> drops = new LinkedList<>();
        ItemStack stack = getPickBlock();
        if (!stack.isEmpty()) {
            drops.add(stack);
        }
        return drops;
    }

    @Override
    public void onNeighborChange() {

        super.onNeighborChange();
        if (type == 0 || type == 2) {
            int powerLevel = getRawRedstoneLevel();
            powerLevel = adjustPowerLevel(powerLevel);
            this.setPowerLevel(powerLevel);
        }
    }

    public int adjustPowerLevel(int powerLevel) {

        if (shouldThreshold()) {
            powerLevel = powerLevel >= threshold ? 15 : 0;
        }
        if (shouldInvert()) {
            powerLevel = 15 - powerLevel;
        }
        return powerLevel;
    }

    public boolean shouldThreshold() {

        return (invert & 2) != 0;
    }

    public boolean shouldInvert() {

        return (invert & 1) == 1;
    }

    public int getRawRedstoneLevel() {

        Direction side = Direction.from3DDataValue(this.side);
        Level world = baseTile.getLevel();
        BlockPos offsetPos = baseTile.getBlockPos().relative(side);
        int level = 0;
        if (world == null || !world.isLoaded(offsetPos)) {
            return 0;
        }
        BlockState state = world.getBlockState(offsetPos);
        Block block = state.getBlock();

        if (type == 0) { // should calc vanilla redstone level
            if (isBlockDuct(block)) {
                if (world.getBlockEntity(offsetPos) instanceof TileGrid t) {
                    Attachment attachment = t.getAttachment(this.side ^ 1);
                    if (attachment != null && !(attachment instanceof Relay && (t.getDuctType() == TDDucts.structure || t.getDuctType() == baseTile.getDuctType()))) {
                        level = attachment.getRSOutput();
                    }
                }
            } else {
                level = Math.max(level, world.getSignal(offsetPos, side));
                if (block == Blocks.REDSTONE_WIRE) {
                    level = Math.max(level, state.getValue(RedStoneWireBlock.POWER));
                }
            }
        }
        if (type == 2) { // should calc comparator redstone level
            if (state.hasAnalogOutputSignal()) {
                level = state.getAnalogOutputSignal(world, offsetPos);
            } else if (state.isRedstoneConductor(world, offsetPos)) {
                BlockPos offset2 = offsetPos.relative(side);
                BlockState otherState = world.getBlockState(offset2);
                if (otherState.hasAnalogOutputSignal()) {
                    level = otherState.getAnalogOutputSignal(world, offset2);
                } else if (otherState.isAir()) {
                    ItemFrame itemFrame = this.findItemFrame(world, side, offset2);
                    if (itemFrame != null) {
                        level = itemFrame.getAnalogOutput();
                    }
                }
            }
        }
        return level;
    }

    @Nullable
    private ItemFrame findItemFrame(Level worldIn, final Direction facing, BlockPos pos) {

        List<ItemFrame> list = worldIn.getEntitiesOfClass(ItemFrame.class, new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1), e -> e != null && e.getDirection() == facing);
        return list.size() == 1 ? list.get(0) : null;
    }

    public boolean isInput() {

        return type == 0 || type == 2;
    }

    public boolean isOutput() {

        return type == 1;
    }

    public int getPowerLevel() {

        if (type == 1) {
            return adjustPowerLevel(powerLevel);
        }
        return powerLevel;
    }

    public void setPowerLevel(int powerLevel) {

        if (this.powerLevel != powerLevel) {
            this.powerLevel = powerLevel;
            GridStructural grid = structureUnit.getGrid();
            if (grid != null) {
                grid.signalsUpToDate = false;
            }
            if (isOutput()) {
                Level world = baseTile.getLevel();
                if (world == null) {
                    return;
                }
                Block block = baseTile.getBlockState().getBlock();
                BlockPos offsetPos = baseTile.getBlockPos().relative(Direction.from3DDataValue(side));
                world.neighborChanged(offsetPos, block, baseTile.getBlockPos());
                world.updateNeighborsAtExceptFromFacing(offsetPos, block, Direction.from3DDataValue(side).getOpposite());
            }
        }
    }

    @Override
    public int getRSOutput() {

        return isOutput() ? getPowerLevel() : 0;
    }

    @Override
    public void checkSignal() {

        GridStructural grid = structureUnit.getGrid();
        if (grid == null || grid.rs == null) {
            return;
        }
        setPowerLevel(grid.rs.redstoneLevels[color]);
    }

    @Override
    public boolean respondsToSignalum() {

        return true;
    }

    @Override
    public void writeToNBT(CompoundTag tag) {

        super.writeToNBT(tag);
        tag.putByte("type", type);
        tag.putByte("invert", invert);
        tag.putByte("threshold", threshold);
        tag.putByte("color", color);
        tag.putByte("power", (byte) powerLevel);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {

        super.readFromNBT(tag);
        this.type = tag.getByte("type");
        if (tag.contains("invert", Tag.TAG_BYTE)) {
            setInvert(tag.getByte("invert"));
        }
        if (tag.contains("threshold", Tag.TAG_BYTE)) {
            setThreshold(tag.getByte("threshold"));
        }
        if (tag.contains("color", Tag.TAG_BYTE)) {
            setColor(tag.getByte("color"));
        }
        powerLevel = tag.getByte("power");
    }

    @Override
    public void addDescriptionToPacket(FriendlyByteBuf packet) {

        packet.writeByte(type);
    }

    @Override
    public void getDescriptionFromPacket(FriendlyByteBuf packet) {

        this.type = packet.readByte();
    }

    @Override
    public boolean openGui(Player player) {

        if (Utils.isClientWorld(baseTile.getLevel())) {
            return true;
        }
        if (player instanceof ServerPlayer serverPlayer && RelayMenus.opener != null) {
            getPacket().sendToPlayer(serverPlayer);
            RelayMenus.opener.open(serverPlayer, this);
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldRSConnect() {

        return true;
    }

    @Override
    public boolean canAddToTile(TileGrid tile) {

        return !tile.getDuctType().isLargeTube();
    }

    public void setInvert(byte invert) {

        this.invert = invert;
    }

    public void setThreshold(byte threshold) {

        this.threshold = threshold;
    }

    public void setColor(byte color) {

        this.color = color;
    }

    public void sendUpdatePacket() {

        getPacket().sendToServer();
    }

    public PacketTileInfo getPacket() {

        PacketTileInfo pkt = getNewPacket();
        pkt.writeByte(type);
        pkt.writeByte(threshold);
        pkt.writeByte(invert);
        pkt.writeByte(color);
        return pkt;
    }

    @Override
    public void handleInfoPacket(FriendlyByteBuf payload, boolean isServer, Player player) {

        super.handleInfoPacket(payload, isServer, player);
        byte prevType = type;
        byte prevColor = color;
        type = payload.readByte();
        threshold = payload.readByte();
        invert = payload.readByte();
        color = payload.readByte();
        if (isServer) {
            baseTile.callNeighborStateChange();
            onNeighborChange();
            GridStructural grid = structureUnit.getGrid();
            if ((type != prevType || color != prevColor) && grid != null) {
                grid.resetRelays();
            }
            baseTile.setChanged();
        }
        baseTile.callBlockUpdate();
    }

    /**
     * Settings copied and pasted with a Redprint (1.12's {@code IPortableData}, data type "RedstoneRelay").
     */
    public void readPortableData(Player player, CompoundTag tag) {

        readFromNBT(tag);
        baseTile.callNeighborStateChange();
        onNeighborChange();
        GridStructural grid = structureUnit.getGrid();
        if (grid != null) {
            grid.resetRelays();
        }
        onNeighborChange();
        baseTile.callBlockUpdate();
    }

    public void writePortableData(Player player, CompoundTag tag) {

        writeToNBT(tag);
    }

}
