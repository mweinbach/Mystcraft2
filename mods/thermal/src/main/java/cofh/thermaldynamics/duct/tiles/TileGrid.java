package cofh.thermaldynamics.duct.tiles;

import cofh.lib.transfer.IEnergyStorage;
import cofh.lib.transfer.IFluidHandler;
import cofh.lib.transfer.IHandlerHost;
import cofh.lib.transfer.IItemHandler;
import cofh.lib.util.Utils;
import cofh.lib.util.raytracer.IndexedVoxelShape;
import cofh.lib.util.raytracer.MultiIndexedVoxelShape;
import cofh.lib.util.raytracer.RayTracer;
import cofh.lib.util.raytracer.VoxelShapeBlockHitResult;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.AttachmentRegistry;
import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.init.TDProps;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import cofh.thermaldynamics.render.DuctRenderData;
import cofh.thermaldynamics.util.TickHandler;
import cofh.thermaldynamics.util.vec.Cuboid6;
import com.google.common.collect.ImmutableSet;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachmentBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.apache.commons.lang3.Validate;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedList;
import java.util.List;

import static cofh.thermaldynamics.duct.ConnectionType.*;

/**
 * Base of every duct block entity: owns the duct units (one per grid type), attachments, covers and per-side
 * connection settings. Ported from Thermal Dynamics 1.12's {@code TileGrid}; CoFH's {@code TileCore} helpers, the
 * Forge capability methods and the CCL hit boxes are replaced by vanilla and Fabric equivalents.
 */
public abstract class TileGrid extends BlockEntity implements IDuctHolder, IHandlerHost, RenderAttachmentBlockEntity {

    public static final int ATTACHMENT_SUB_HIT = 14;
    public static final int COVER_SUB_HIT = 20;
    public static Cuboid6[] subSelection = new Cuboid6[12];
    public static Cuboid6 selection;
    public static Cuboid6[] subSelection_large = new Cuboid6[12];
    public static Cuboid6 selectionlarge;

    static {
        TileGrid.genSelectionBoxes(TileGrid.subSelection, 0, 0.25, 0.2, 0.8);
        TileGrid.genSelectionBoxes(TileGrid.subSelection, 6, 0.3, 0.3, 0.7);
        TileGrid.selection = new Cuboid6(0.3, 0.3, 0.3, 0.7, 0.7, 0.7);

        TileGrid.genSelectionBoxes(TileGrid.subSelection_large, 0, 0.1, 0.1, 0.9);
        TileGrid.genSelectionBoxes(TileGrid.subSelection_large, 6, 0.1, 0.1, 0.9);
        TileGrid.selectionlarge = new Cuboid6(0.1, 0.1, 0.1, 0.9, 0.9, 0.9);
    }

    @Nullable
    public AttachmentData attachmentData;
    @Nullable
    public BlockDuct.ConnectionType[] clientConnections;
    @Nullable
    private ConnectionType[] connectionTypes;

    @Nullable
    private VoxelShape shapeCache;
    @Nullable
    private VoxelShape collisionCache;

    public TileGrid(Duct duct, BlockPos pos, BlockState state) {

        super(duct.tileType, pos, state);
    }

    public static void genSelectionBoxes(Cuboid6[] subSelection, int i, double min, double min2, double max2) {

        subSelection[i] = new Cuboid6(min2, 0.0, min2, max2, min, max2);
        subSelection[i + 1] = new Cuboid6(min2, 1.0 - min, min2, max2, 1.0, max2);
        subSelection[i + 2] = new Cuboid6(min2, min2, 0.0, max2, max2, min);
        subSelection[i + 3] = new Cuboid6(min2, min2, 1.0 - min, max2, max2, 1.0);
        subSelection[i + 4] = new Cuboid6(0.0, min2, min2, min, max2, max2);
        subSelection[i + 5] = new Cuboid6(1.0 - min, min2, min2, 1.0, max2, max2);
    }

    public abstract Iterable<DuctUnit> getDuctUnits();

    @Override
    public boolean isSideBlocked(int side) {

        Attachment attachment = getAttachment(side);
        return attachment != null && !attachment.allowDuctConnection() || (connectionTypes != null && !connectionTypes[side].allowTransfer);
    }

    // region LIFECYCLE

    /**
     * 1.12's {@code invalidate()} and {@code onChunkUnload()} did the same thing; vanilla calls {@code setRemoved}
     * for both block removal and chunk unload.
     */
    @Override
    public void setRemoved() {

        if (level != null && Utils.isServerWorld(level)) {
            for (DuctUnit unit : getDuctUnits()) {
                unit.invalidate();
            }
        }
        super.setRemoved();
    }

    private boolean initialLightChecked;

    /**
     * Light that depends on the block entity (luminous fluids in windowed Fluiducts, Luxducts) is not part of the light a
     * chunk is loaded or relit with, because the light engine only sees block states. Once the duct has joined its
     * grid after loading, re-check the light at its position so it is right without waiting for the next change.
     */
    public void checkInitialLight() {

        if (initialLightChecked || level == null || Utils.isClientWorld(level)) {
            return;
        }
        initialLightChecked = true;
        if (getLightValue() > 0) {
            level.getChunkSource().getLightEngine().checkBlock(worldPosition);
        }
    }

    protected void onAttachmentsChanged() {

        for (DuctUnit ductUnit : getDuctUnits()) {
            MultiBlockGrid grid = ductUnit.getGrid();
            if (grid != null) {
                grid.destroyAndRecreate();
            }
        }
    }

    public void onNeighborBlockChange() {

        if (level == null || Utils.isClientWorld(level)) {
            return;
        }
        if (isRemoved()) {
            return;
        }
        BlockEntity[] tiles = new BlockEntity[6];
        IDuctHolder[] holders = new IDuctHolder[6];

        for (int i = 0; i < 6; i++) {
            BlockEntity adjacentTileEntity = getAdjacentTileEntity(i);
            tiles[i] = adjacentTileEntity;
            if (adjacentTileEntity instanceof IDuctHolder) {
                holders[i] = (IDuctHolder) adjacentTileEntity;
            } else if (adjacentTileEntity == null && connectionTypes != null) {
                if (getConnectionType(i) == BLOCKED) {
                    setConnectionType(i, NORMAL);
                }
            }
        }
        int renderHash = getRenderHash();
        int tileHash = getTileHash();

        if (attachmentData != null) {
            for (Attachment attachment : attachmentData.attachments) {
                if (attachment != null) {
                    attachment.onNeighborChange();
                }
            }
        }
        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.updateAllSides(tiles, holders);
        }
        if (renderHash != getRenderHash()) {
            callBlockUpdate();
        }
        if (tileHash != getTileHash()) {
            callNeighborStateChange();
        }
    }

    public void onNeighborTileChange(BlockPos pos) {

        if (level == null || Utils.isClientWorld(level)) {
            return;
        }
        int renderHash = getRenderHash();

        byte side = (byte) getNeighborDirection(getBlockPos(), pos).ordinal();

        if (attachmentData != null) {
            Attachment attachment = attachmentData.attachments[side];
            if (attachment != null) {
                attachment.onNeighborChange();
            }
        }
        BlockEntity adjacentTileEntity = getAdjacentTileEntity(side);
        IDuctHolder holder = adjacentTileEntity instanceof IDuctHolder ? (IDuctHolder) adjacentTileEntity : null;

        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.updateSide(adjacentTileEntity, holder, side);
        }
        if (renderHash != getRenderHash()) {
            callBlockUpdate();
        }
    }

    public Direction getNeighborDirection(BlockPos pos, BlockPos neighbor) {

        int dx = pos.getX() - neighbor.getX();

        if (dx == 0) {
            int dz = pos.getZ() - neighbor.getZ();
            if (dz == 0) {
                int dy = pos.getY() - neighbor.getY();
                if (dy >= 1) {
                    return Direction.DOWN;
                } else {
                    return Direction.UP;
                }
            } else if (dz >= 1) {
                return Direction.NORTH;
            } else {
                return Direction.SOUTH;
            }
        } else if (dx >= 1) {
            return Direction.WEST;
        } else {
            return Direction.EAST;
        }
    }

    /**
     * The block entity next to this one, or null if that chunk is not loaded (so ducts never load chunks).
     */
    @Nullable
    public BlockEntity getAdjacentTileEntity(int side) {

        if (level == null) {
            return null;
        }
        BlockPos adj = worldPosition.relative(Direction.from3DDataValue(side));
        return level.isLoaded(adj) ? level.getBlockEntity(adj) : null;
    }

    private int getTileHash() {

        int hash = 0;

        for (int i = 0; i < 6; i++) {
            for (DuctUnit unit : getDuctUnits()) {
                hash = hash * 31 + ((unit.isInput(i) || unit.isOutput(i)) ? 1 : 0);
            }
        }
        return hash;
    }

    private int getRenderHash() {

        int prev = 0;

        for (int i = 0; i < 6; i++) {
            BlockDuct.ConnectionType type = getVisualConnectionType(i);
            prev = prev * 31 + type.ordinal();
        }
        return prev;
    }
    // endregion

    // region CONNECTIONS
    public void setConnectionType(int i, ConnectionType type) {

        if (connectionTypes == null) {
            if (type == NORMAL) {
                return;
            }
            connectionTypes = new ConnectionType[]{NORMAL, NORMAL, NORMAL, NORMAL, NORMAL, NORMAL};
            connectionTypes[i] = type;
        } else {
            connectionTypes[i] = type;
            if (type == NORMAL) {
                boolean allNormal = true;
                for (ConnectionType connectionType : connectionTypes) {
                    if (connectionType != NORMAL) {
                        allNormal = false;
                        break;
                    }
                }
                if (allNormal) {
                    connectionTypes = null;
                }
            }
        }
        setChanged();
    }

    public ConnectionType getConnectionType(int i) {

        if (attachmentData != null) {
            Attachment attachment = attachmentData.attachments[i];
            if (attachment != null) {
                return attachment.allowDuctConnection() ? NORMAL : attachment.allowEnergyConnection() ? ENERGY : BLOCKED;
            }
        }
        ConnectionType[] connectionTypes = this.connectionTypes;

        if (connectionTypes == null) {
            return NORMAL;
        }
        return connectionTypes[i];
    }

    /**
     * 1.12 watched neighbouring chunks for unloads. On 1.19 a neighbour unloading unloads its block entity, which
     * removes it from its grid; cached neighbour handlers are refreshed on the next neighbour update.
     */
    public boolean checkForChunkUnload() {

        return false;
    }
    // endregion

    // region ATTACHMENTS
    public boolean addAttachment(Attachment attachment) {

        if (attachmentData != null && attachmentData.attachments[attachment.side] != null) {
            return false;
        }
        if (level == null || Utils.isClientWorld(level)) {
            return true;
        }
        if (attachmentData == null) {
            attachmentData = new AttachmentData();
        }
        attachmentData.attachments[attachment.side] = attachment;

        callNeighborStateChange();
        onNeighborBlockChange();
        onAttachmentsChanged();
        callBlockUpdate();
        setChanged();
        return true;
    }

    public boolean removeAttachment(Attachment attachment) {

        if (attachment == null || attachmentData == null) {
            return false;
        }
        attachmentData.attachments[attachment.side] = null;

        callNeighborStateChange();
        onNeighborBlockChange();
        onAttachmentsChanged();
        callBlockUpdate();
        setChanged();
        return true;
    }

    public boolean addCover(Cover cover) {

        if (attachmentData != null && attachmentData.covers[cover.side] != null) {
            return false;
        }
        if (level == null || Utils.isClientWorld(level)) {
            return true;
        }
        if (attachmentData == null) {
            attachmentData = new AttachmentData();
        }
        attachmentData.covers[cover.side] = cover;

        callBlockUpdate();
        setChanged();
        return true;
    }

    public boolean removeCover(byte side) {

        if (attachmentData == null || attachmentData.covers[side] == null) {
            return false;
        }
        attachmentData.covers[side] = null;

        callBlockUpdate();
        setChanged();
        return true;
    }

    /** The 1.12 sub-hit the player is looking at, or -1. */
    public int getSubHit(Player player) {

        BlockHitResult rayTrace = RayTracer.retrace(player, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE);
        if (rayTrace instanceof VoxelShapeBlockHitResult result && rayTrace.getBlockPos().equals(worldPosition)) {
            return result.subHit;
        }
        return -1;
    }

    @Nullable
    public Attachment getAttachmentSelected(Player player) {

        if (attachmentData == null) {
            return null;
        }
        int subHit = getSubHit(player);
        if (subHit >= ATTACHMENT_SUB_HIT && subHit < ATTACHMENT_SUB_HIT + 6) {
            return attachmentData.attachments[subHit - ATTACHMENT_SUB_HIT];
        }
        if (subHit >= COVER_SUB_HIT && subHit < COVER_SUB_HIT + 6) {
            return attachmentData.covers[subHit - COVER_SUB_HIT];
        }
        return null;
    }

    @Nullable
    public Attachment getAttachment(int side) {

        AttachmentData attachmentData = this.attachmentData;
        if (attachmentData == null) {
            return null;
        }
        return attachmentData.attachments[side];
    }

    @Nullable
    public Cover getCover(int side) {

        if (attachmentData == null) {
            return null;
        }
        return attachmentData.covers[side];
    }
    // endregion

    public int getLightValue() {

        int light = 0;
        for (DuctUnit ductUnit : getDuctUnits()) {
            light = Math.max(light, ductUnit.getLightValue());
        }
        return light;
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);

        if (nbt.contains(TAG_SYNC, Tag.TAG_BYTE_ARRAY)) {
            // Client: the description written by getUpdateTag.
            handleTilePacket(new FriendlyByteBuf(Unpooled.wrappedBuffer(nbt.getByteArray(TAG_SYNC))));
            return;
        }
        attachmentData = null;
        readAttachmentsFromNBT(nbt);
        readCoversFromNBT(nbt);

        for (DuctUnit ductUnit : getDuctUnits()) {
            String key = ductUnit.getToken().key;
            if (nbt.contains(key, Tag.TAG_COMPOUND)) {
                ductUnit.readFromNBT(nbt.getCompound(key));
            }
        }
        connectionTypes = null;
        if (nbt.contains("Connections", Tag.TAG_BYTE_ARRAY)) {
            connectionTypes = new ConnectionType[6];
            byte[] connections = nbt.getByteArray("Connections");
            boolean flag = false;
            for (int i = 0; i < 6; i++) {
                ConnectionType connectionType = ConnectionType.VALUES[connections[i]];
                if (connectionType != NORMAL) {
                    flag = true;
                }
                connectionTypes[i] = connectionType;
            }
            if (!flag) {
                connectionTypes = null;
            }
        }
        for (DuctUnit ductUnit : getDuctUnits()) {
            TickHandler.addMultiBlockToCalculate(ductUnit);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);

        writeAttachmentsToNBT(nbt);
        writeCoversToNBT(nbt);

        for (DuctUnit ductUnit : getDuctUnits()) {
            CompoundTag tag = ductUnit.saveToNBT();
            if (tag != null) {
                nbt.put(ductUnit.getToken().key, tag);
            }
        }
        if (connectionTypes != null) {
            byte[] connections = new byte[6];
            for (int i = 0; i < 6; i++) {
                connections[i] = (byte) connectionTypes[i].ordinal();
            }
            nbt.putByteArray("Connections", connections);
        }
    }

    public void readAttachmentsFromNBT(CompoundTag nbt) {

        ListTag list = nbt.getList("Attachments", Tag.TAG_COMPOUND);

        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            byte side = tag.getByte("side");
            if (attachmentData == null) {
                attachmentData = new AttachmentData();
            }
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
            Attachment attachment = id == null ? null : AttachmentRegistry.createAttachment(this, side, id);
            if (attachment != null) {
                attachmentData.attachments[side] = attachment;
                attachment.readFromNBT(tag);
            }
        }
    }

    public void writeAttachmentsToNBT(CompoundTag nbt) {

        ListTag list = new ListTag();
        if (attachmentData != null) {
            for (byte i = 0; i < 6; i++) {
                Attachment attachment = attachmentData.attachments[i];
                if (attachment != null) {
                    CompoundTag tag = new CompoundTag();
                    tag.putByte("side", i);
                    tag.putString("id", attachment.getId().toString());
                    attachment.writeToNBT(tag);
                    list.add(tag);
                }
            }
        }
        nbt.put("Attachments", list);
    }

    public void readCoversFromNBT(CompoundTag nbt) {

        ListTag list = nbt.getList("Covers", Tag.TAG_COMPOUND);

        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            byte side = tag.getByte("side");
            if (attachmentData == null) {
                attachmentData = new AttachmentData();
            }
            Cover cover = new Cover(this, side);
            cover.readFromNBT(tag);
            if (cover.state != null) {
                attachmentData.covers[side] = cover;
            }
        }
    }

    public void writeCoversToNBT(CompoundTag nbt) {

        if (attachmentData == null) {
            return;
        }
        ListTag list = new ListTag();
        for (byte i = 0; i < 6; i++) {
            if (attachmentData.covers[i] != null) {
                CompoundTag tag = new CompoundTag();
                tag.putByte("side", i);
                attachmentData.covers[i].writeToNBT(tag);
                list.add(tag);
            }
        }
        nbt.put("Covers", list);
    }
    // endregion

    // region SERVER -> CLIENT
    static final String TAG_SYNC = "TDSync";

    /**
     * 1.12's tile description packet, carried as a byte array in the vanilla update tag.
     */
    @Override
    public CompoundTag getUpdateTag() {

        FriendlyByteBuf payload = new FriendlyByteBuf(Unpooled.buffer());
        writeTilePacket(payload);
        byte[] bytes = new byte[payload.readableBytes()];
        payload.readBytes(bytes);
        CompoundTag tag = new CompoundTag();
        tag.putByteArray(TAG_SYNC, bytes);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {

        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void writeTilePacket(FriendlyByteBuf payload) {

        for (int i = 0; i < 6; i++) {
            payload.writeByte(getVisualConnectionType(i).ordinal());
        }
        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.writeToTilePacket(payload);
        }
        if (attachmentData == null) {
            payload.writeByte(0);
            payload.writeByte(0);
            return;
        }
        int attachmentMask = 0;
        for (byte i = 0; i < 6; i++) {
            if (attachmentData.attachments[i] != null) {
                attachmentMask |= (1 << i);
            }
        }
        payload.writeByte(attachmentMask);
        for (byte i = 0; i < 6; i++) {
            if (attachmentData.attachments[i] != null) {
                payload.writeUtf(attachmentData.attachments[i].getId().toString());
                attachmentData.attachments[i].addDescriptionToPacket(payload);
            }
        }
        int coverMask = 0;
        for (byte i = 0; i < 6; i++) {
            if (attachmentData.covers[i] != null) {
                coverMask |= (1 << i);
            }
        }
        payload.writeByte(coverMask);
        for (byte i = 0; i < 6; i++) {
            if (attachmentData.covers[i] != null) {
                attachmentData.covers[i].addDescriptionToPacket(payload);
            }
        }
    }

    public void handleTilePacket(FriendlyByteBuf payload) {

        if (clientConnections == null) {
            clientConnections = new BlockDuct.ConnectionType[6];
        }
        for (int i = 0; i < 6; i++) {
            BlockDuct.ConnectionType connectionType = BlockDuct.ConnectionType.VALUES[payload.readByte()];
            clientConnections[i] = connectionType;
        }
        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.handleTilePacket(payload);
        }
        int attachmentMask = payload.readByte();
        for (byte i = 0; i < 6; i++) {
            if ((attachmentMask & (1 << i)) != 0) {
                if (attachmentData == null) {
                    attachmentData = new AttachmentData();
                }
                ResourceLocation id = new ResourceLocation(payload.readUtf());
                attachmentData.attachments[i] = AttachmentRegistry.createAttachment(this, i, id);
                attachmentData.attachments[i].getDescriptionFromPacket(payload);
            } else if (attachmentData != null) {
                attachmentData.attachments[i] = null;
            }
        }
        int coverMask = payload.readByte();
        for (byte i = 0; i < 6; i++) {
            if ((coverMask & (1 << i)) != 0) {
                if (attachmentData == null) {
                    attachmentData = new AttachmentData();
                }
                attachmentData.covers[i] = new Cover(this, i);
                attachmentData.covers[i].getDescriptionFromPacket(payload);
            } else if (attachmentData != null) {
                attachmentData.covers[i] = null;
            }
        }
        if (coverMask == 0 && attachmentMask == 0) {
            attachmentData = null;
        }
        callBlockUpdate();
    }

    /**
     * Server: sends the description to watching clients. Client: re-renders the block. 1.12's
     * {@code TileCore#callBlockUpdate}.
     */
    public void callBlockUpdate() {

        shapeCache = null;
        collisionCache = null;
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, 3);
    }

    public void callNeighborStateChange() {

        if (level != null) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    /**
     * Information packets from GUIs and the server. The first byte routes to a duct unit (0) or an attachment (1-6),
     * as in 1.12.
     */
    public void handleTileInfoPacket(FriendlyByteBuf payload, boolean isServer, Player thePlayer) {

        byte b = payload.readByte();

        if (b == 0) {
            byte t = payload.readByte();
            DuctToken token = DuctToken.TOKENS[t];
            DuctUnit duct = Validate.notNull((DuctUnit) getDuct(token));
            duct.handleInfoPacket(payload, isServer, thePlayer);
        } else if (b >= 1 && b <= 6) {
            Validate.notNull(getAttachment(b - 1)).handleInfoPacket(payload, isServer, thePlayer);
        }
    }
    // endregion

    @Nonnull
    public BlockDuct.ConnectionType getVisualConnectionType(int side) {

        if (level != null && Utils.isClientWorld(level)) {
            if (clientConnections == null) {
                return BlockDuct.ConnectionType.NONE;
            }
            return clientConnections[side];
        }
        Attachment attachment = getAttachment(side);
        if (attachment != null) {
            return attachment.getNeighborType();
        } else {
            BlockDuct.ConnectionType connectionType = BlockDuct.ConnectionType.NONE;

            for (DuctUnit ductUnit : getDuctUnits()) {
                BlockDuct.ConnectionType ductType = ductUnit.getRenderConnectionType(side);
                connectionType = BlockDuct.ConnectionType.getPriority(connectionType, ductType);
            }
            return connectionType;
        }
    }

    public abstract Duct getDuctType();

    /** See {@link DuctUnit#getBaseTextureVariant()}. */
    public int getBaseTextureVariant() {

        return 0;
    }

    public int x() {

        return getBlockPos().getX();
    }

    public int y() {

        return getBlockPos().getY();
    }

    public int z() {

        return getBlockPos().getZ();
    }

    public Level world() {

        return getLevel();
    }

    public boolean isUsable(Player player) {

        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0D;
    }

    public boolean isPowered() {

        return level != null && level.hasNeighborSignal(worldPosition);
    }

    // region REDSTONE LOGIC
    public int getRedstonePower(BlockPos pos, Direction facing) {

        if (level == null || !level.isLoaded(pos)) {
            return 0;
        }
        return level.getSignal(pos, facing);
    }

    public boolean isBlockPowered(BlockPos pos) {

        for (Direction dir : Direction.values()) {
            if (getRedstonePower(pos.relative(dir), dir) > 0) {
                return true;
            }
        }
        return false;
    }
    // endregion

    public boolean openGui(Player player) {

        int subHit = getSubHit(player);

        if (subHit > 13 && subHit < 20) {
            Attachment attachment = getAttachment(subHit - 14);
            if (attachment != null) {
                return attachment.openGui(player);
            }
        }
        for (DuctUnit ductUnit : getDuctUnits()) {
            if (ductUnit.openGui(player)) {
                return true;
            }
        }
        return false;
    }

    // region SHAPES
    public void addTraceableCuboids(List<IndexedVoxelShape> cuboids) {

        if (!getDuctType().isLargeTube()) {
            addTraceableCuboids(cuboids, TileGrid.selection, TileGrid.subSelection);
        } else {
            addTraceableCuboids(cuboids, TileGrid.selectionlarge, TileGrid.subSelection_large);
        }
    }

    public void addTraceableCuboids(List<IndexedVoxelShape> cuboids, Cuboid6 centerSelection, Cuboid6[] subSelection) {

        for (int i = 0; i < 6; i++) {
            BlockDuct.ConnectionType renderConnectionType = getVisualConnectionType(i);

            // Add ATTACHMENT sides
            Attachment attachment = getAttachment(i);
            if (attachment != null) {
                cuboids.add(new IndexedVoxelShape(attachment.getCuboid().shape(), i + 14));

                if (renderConnectionType != BlockDuct.ConnectionType.NONE) {
                    cuboids.add(new IndexedVoxelShape(subSelection[i + 6].shape(), i + 14));
                }
            }
            Cover cover = getCover(i);
            if (cover != null) {
                cuboids.add(new IndexedVoxelShape(cover.getCuboid().shape(), i + 20));
            }
            // Add TILE sides
            switch (renderConnectionType) {
                case TILE_CONNECTION -> cuboids.add(new IndexedVoxelShape(subSelection[i].shape(), i));
                case DUCT, CLEAN_DUCT -> cuboids.add(new IndexedVoxelShape(subSelection[i + 6].shape(), i + 6));
                case STRUCTURE_CONNECTION, STRUCTURE_CLEAN -> cuboids.add(new IndexedVoxelShape(subSelection[i + 6].shape(), i));
                default -> {
                }
            }
        }
        cuboids.add(new IndexedVoxelShape(centerSelection.shape(), 13));
    }

    /** The outline/selection shape, with each part indexed by its 1.12 sub-hit. */
    public VoxelShape getShape() {

        VoxelShape shape = shapeCache;
        if (shape == null) {
            List<IndexedVoxelShape> cuboids = new LinkedList<>();
            addTraceableCuboids(cuboids);
            shapeCache = shape = new MultiIndexedVoxelShape(ImmutableSet.copyOf(cuboids));
        }
        return shape;
    }

    /** The collision boxes of 1.12's {@code BlockDuct#addCollisionBoxToList}. */
    public VoxelShape getCollisionShape() {

        VoxelShape shape = collisionCache;
        if (shape == null) {
            float min = getDuctType().isLargeTube() ? 0.05F : 0.3F;
            float max = 1 - min;
            shape = Shapes.box(min, min, min, max, max, max);
            for (byte i = 0; i < 6; i++) {
                Attachment attachment = getAttachment(i);
                if (attachment != null) {
                    shape = Shapes.or(shape, attachment.getCuboid().shape());
                }
                Cover cover = getCover(i);
                if (cover != null) {
                    shape = Shapes.or(shape, cover.getCuboid().shape());
                }
            }
            if (getVisualConnectionType(0).renderDuct()) {
                shape = Shapes.or(shape, Shapes.box(min, 0.0F, min, max, max, max));
            }
            if (getVisualConnectionType(1).renderDuct()) {
                shape = Shapes.or(shape, Shapes.box(min, min, min, max, 1.0F, max));
            }
            if (getVisualConnectionType(2).renderDuct()) {
                shape = Shapes.or(shape, Shapes.box(min, min, 0.0F, max, max, max));
            }
            if (getVisualConnectionType(3).renderDuct()) {
                shape = Shapes.or(shape, Shapes.box(min, min, min, max, max, 1.0F));
            }
            if (getVisualConnectionType(4).renderDuct()) {
                shape = Shapes.or(shape, Shapes.box(0.0F, min, min, max, max, max));
            }
            if (getVisualConnectionType(5).renderDuct()) {
                shape = Shapes.or(shape, Shapes.box(min, min, min, 1.0F, max, max));
            }
            collisionCache = shape = shape.optimize();
        }
        return shape;
    }
    // endregion

    /**
     * A wrench used on the duct: toggles the connection of the side looked at, or wrenches an attachment or cover off.
     */
    public boolean onWrench(Player player, Direction side) {

        int subHit = getSubHit(player);
        if (subHit < 0) {
            return false;
        }
        if (subHit <= 13) {
            int i = subHit == 13 ? side.ordinal() : subHit < 6 ? subHit : subHit - 6;
            onNeighborBlockChange();

            for (DuctUnit ductUnit : getDuctUnits()) {
                // This only happens with TRANSPORT ducts.
                if (ductUnit.onWrench(player, i)) {
                    callNeighborStateChange();

                    for (DuctUnit ductUnit2 : getDuctUnits()) {
                        if (ductUnit2.grid != null) {
                            ductUnit2.grid.destroyAndRecreate();
                        }
                    }
                    callBlockUpdate();
                    return true;
                }
            }
            setConnectionType((byte) i, getConnectionType(i).next());
            BlockEntity tile = getAdjacentTileEntity(i);

            if (tile instanceof TileGrid) {
                ((TileGrid) tile).setConnectionType((byte) (i ^ 1), getConnectionType(i));
            }
            for (DuctUnit ductUnit : getDuctUnits()) {
                if (ductUnit.grid != null) {
                    ductUnit.grid.destroyAndRecreate();
                }
            }
            callNeighborStateChange();
            onNeighborBlockChange();
            if (tile instanceof TileGrid other) {
                other.onNeighborBlockChange();
            }
            callBlockUpdate();
            return true;
        }
        if (subHit < 20) {
            Attachment attachment = getAttachment(subHit - 14);
            return attachment != null && attachment.onWrenched();
        }
        if (subHit < 26) {
            Cover cover = getCover(subHit - 20);
            return cover != null && cover.onWrenched();
        }
        return false;
    }

    public void onPlacedBy(@Nullable LivingEntity living, ItemStack stack) {

        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.onPlaced(living, stack);
        }
        if (level != null && Utils.isServerWorld(level)) {
            for (DuctUnit ductUnit : getDuctUnits()) {
                TickHandler.addMultiBlockToCalculate(ductUnit);
            }
        }
    }

    public void randomDisplayTick() {

        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.randomDisplayTick();
        }
    }

    public ItemStack getDrop() {

        ItemStack stack = new ItemStack(getBlockState().getBlock());

        for (DuctUnit ductUnit : getDuctUnits()) {
            stack = ductUnit.addNBTToItemStackDrop(stack);
        }
        return stack;
    }

    public void dropAdditional(List<ItemStack> ret) {

        for (DuctUnit ductUnit : getDuctUnits()) {
            ductUnit.dropAdditional(ret);
        }
    }

    // region IHandlerHost
    @Nullable
    @Override
    public IEnergyStorage getEnergyStorage(@Nullable Direction side) {

        if (side != null && getVisualConnectionType(side.ordinal()).renderDuct()) {
            for (DuctUnit<?, ?, ?> ductUnit : getDuctUnits()) {
                IEnergyStorage storage = ductUnit.getEnergyStorage(side);
                if (storage != null) {
                    return storage;
                }
            }
        }
        return null;
    }

    @Nullable
    @Override
    public IItemHandler getItemHandler(@Nullable Direction side) {

        if (side != null && getVisualConnectionType(side.ordinal()).renderDuct()) {
            for (DuctUnit<?, ?, ?> ductUnit : getDuctUnits()) {
                IItemHandler handler = ductUnit.getItemHandler(side);
                if (handler != null) {
                    return handler;
                }
            }
        }
        return null;
    }

    @Nullable
    @Override
    public IFluidHandler getFluidHandler(@Nullable Direction side) {

        if (side != null && getVisualConnectionType(side.ordinal()).renderDuct()) {
            for (DuctUnit<?, ?, ?> ductUnit : getDuctUnits()) {
                IFluidHandler handler = ductUnit.getFluidHandler(side);
                if (handler != null) {
                    return handler;
                }
            }
        }
        return null;
    }
    // endregion

    /** 1.12's {@code ITileInfo}: what a probe reports about the duct and the attachment looked at. */
    public void getTileInfo(List<Component> info, Direction side, Player player, boolean debug) {

        for (DuctUnit ductUnit : getDuctUnits()) {
            if (TDProps.showDebugInfo) {
                info.add(Component.literal(ductUnit.toString()));
            }
            MultiBlockGrid grid = ductUnit.getGrid();
            if (grid != null) {
                info.add(Component.translatable("info.thermaldynamics.info.duct"));
                grid.addInfo(info, player, debug || TDProps.showDebugInfo);
            } else if (TDProps.showDebugInfo) {
                info.add(Component.literal("No Grid"));
            }
            if (TDProps.showDebugInfo) {
                StringBuilder builder;
                if (connectionTypes != null) {
                    builder = new StringBuilder("  Con={");
                    for (int i = 0; i < 6; i++) {
                        builder.append(getConnectionType(i).name().charAt(0));
                    }
                    info.add(Component.literal(builder.toString()));
                }
                builder = new StringBuilder("  Vis={");
                for (int i = 0; i < 6; i++) {
                    builder.append(getVisualConnectionType(i).name().charAt(0));
                }
                info.add(Component.literal(builder.append("}").toString()));
            }
        }
        Attachment attachment = getAttachmentSelected(player);
        if (attachment != null) {
            info.add(Component.translatable("info.thermaldynamics.info.attachment"));
            int v = info.size();
            attachment.addInfo(info, player, debug);
            if (info.size() == v) {
                info.remove(v - 1);
            }
        }
    }

    // region RENDER
    @Override
    public Object getRenderAttachmentData() {

        return DuctRenderData.of(this);
    }
    // endregion

    /* ATTACHMENTS */
    public static class AttachmentData {

        public final Attachment[] attachments = new Attachment[6];
        public final Cover[] covers = new Cover[6];
    }

}
