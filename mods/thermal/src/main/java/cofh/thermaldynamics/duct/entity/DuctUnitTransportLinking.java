package cofh.thermaldynamics.duct.entity;

import cofh.lib.util.Utils;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.multiblock.IGridTile;
import cofh.thermaldynamics.multiblock.Route;
import cofh.thermaldynamics.multiblock.RouteCache;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The Long Range Linking Viaduct (1.12's "crossover"): the end of a Long Range Viaduct line. Using it follows each
 * adjacent long range line and links it to the Linking Viaduct at its other end, which joins both Viaduct networks;
 * travellers pause to charge before taking a long range line. Ported from Thermal Dynamics 1.12.
 */
public class DuctUnitTransportLinking extends DuctUnitTransportBase {

    final static SidedBlockPos clientValue = SidedBlockPos.ORIGIN;
    public static byte CHARGE_TIME = 20;
    final SidedBlockPos[] rangePos = new SidedBlockPos[6];

    /**
     * Dimensional links in progress: the Linking Viaduct each player used first. Server only, not saved.
     */
    static final Map<UUID, GlobalPos> PENDING_DIMENSIONAL_LINKS = new HashMap<>();

    /** The Linking Viaduct this one is paired with in another dimension, if any (not in 1.12, see {@link #link}). */
    @Nullable
    GlobalPos dimensionalLink;

    public DuctUnitTransportLinking(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    protected void handleTileSideUpdate(@Nullable BlockEntity tile, @Nullable IDuctHolder holder, byte side, @Nonnull ConnectionType type, byte oppositeSide) {

        SidedBlockPos sidedBlockPos = rangePos[side];

        if (sidedBlockPos != null) {
            if (tile != null) {
                Level world = world();
                if (world != null && world.isLoaded(sidedBlockPos.pos)) {
                    BlockEntity distantTile = world.getBlockEntity(sidedBlockPos.pos);
                    DuctUnitTransportBase transportBase = IDuctHolder.getTokenFromTile(distantTile, DuctToken.TRANSPORT);

                    if (transportBase != null && transportBase.isCrossover()) {
                        super.handleTileSideUpdate(distantTile, (IDuctHolder) distantTile, side, type, (byte) sidedBlockPos.side.ordinal());
                        return;
                    }
                    rangePos[side] = null;
                }
            } else {
                rangePos[side] = null;
            }
        }
        super.handleTileSideUpdate(tile, holder, side, type, oppositeSide);
    }

    /** Whether the side is linked to a distant Linking Viaduct. */
    public boolean isLinked(int side) {

        return rangePos[side] != null;
    }

    @Nullable
    public BlockPos getLinkedPos(int side) {

        return rangePos[side] == null ? null : rangePos[side].pos;
    }

    /**
     * 1.12: never an end point. A dimensionally linked Linking Viaduct is one, so routes from the network's Viaducts
     * reach it; the directory lists the far network's end points through it instead of itself.
     */
    @Override
    public boolean isOutput() {

        return dimensionalLink != null;
    }

    @Nullable
    public GlobalPos getDimensionalLinkPos() {

        return dimensionalLink;
    }

    /**
     * The paired Linking Viaduct in the other dimension, if the pairing is still mutual. With {@code load}, the far
     * chunk is loaded; a far block that is no longer a Linking Viaduct paired back ends the link.
     */
    @Nullable
    public DuctUnitTransportLinking getDimensionalLink(boolean load) {

        GlobalPos link = dimensionalLink;
        if (link == null || !(world() instanceof ServerLevel level)) {
            return null;
        }
        ServerLevel far = level.getServer().getLevel(link.dimension());
        if (far == null || (!load && !far.isLoaded(link.pos()))) {
            return null;
        }
        BlockEntity tile = far.getBlockEntity(link.pos());
        if (IDuctHolder.getTokenFromTile(tile, DuctToken.TRANSPORT) instanceof DuctUnitTransportLinking remote) {
            GlobalPos back = remote.dimensionalLink;
            if (back != null && back.dimension().equals(level.dimension()) && back.pos().equals(pos())) {
                return remote;
            }
        }
        setDimensionalLink(null);
        return null;
    }

    void setDimensionalLink(@Nullable GlobalPos link) {

        if (Objects.equals(link, dimensionalLink)) {
            return;
        }
        dimensionalLink = link;
        parent.setChanged();
        if (grid != null) {
            grid.destroyAndRecreate();
        }
    }

    /**
     * Pairs Linking Viaducts in two dimensions: the first one a player uses (that has no Long Range Viaduct beside it)
     * is remembered, the second, in another dimension, completes the pair. Thermal Dynamics never linked dimensions:
     * 1.12's {@code EntityTransport#teleport} was written but never called. This is the smallest addition that uses
     * it.
     */
    void linkDimension(Player player) {

        if (!(world() instanceof ServerLevel level)) {
            return;
        }
        GlobalPos here = GlobalPos.of(level.dimension(), pos().immutable());
        GlobalPos first = PENDING_DIMENSIONAL_LINKS.remove(player.getUUID());
        if (first == null || first.equals(here)) {
            PENDING_DIMENSIONAL_LINKS.put(player.getUUID(), here);
            player.sendSystemMessage(Component.translatable("info.thermaldynamics.transport.dimension.start"));
            return;
        }
        if (first.dimension().equals(here.dimension())) {
            PENDING_DIMENSIONAL_LINKS.put(player.getUUID(), here);
            player.sendSystemMessage(Component.translatable("info.thermaldynamics.transport.dimension.same"));
            return;
        }
        ServerLevel farLevel = level.getServer().getLevel(first.dimension());
        BlockEntity tile = farLevel == null ? null : farLevel.getBlockEntity(first.pos());
        if (!(IDuctHolder.getTokenFromTile(tile, DuctToken.TRANSPORT) instanceof DuctUnitTransportLinking far)) {
            PENDING_DIMENSIONAL_LINKS.put(player.getUUID(), here);
            player.sendSystemMessage(Component.translatable("info.thermaldynamics.transport.dimension.start"));
            return;
        }
        // Each end gives up any older pairing.
        unpair();
        far.unpair();
        setDimensionalLink(first);
        far.setDimensionalLink(here);
        player.sendSystemMessage(Component.translatable("info.thermaldynamics.transport.dimension.linked", first.dimension().location().toString(), first.pos().getX(), first.pos().getY(), first.pos().getZ()));
    }

    private void unpair() {

        DuctUnitTransportLinking old = getDimensionalLink(true);
        if (old != null) {
            old.setDimensionalLink(null);
        }
        setDimensionalLink(null);
    }

    @Override
    public boolean isRoutable() {

        return true;
    }

    @Override
    public boolean isCrossover() {

        return true;
    }

    @Override
    public Route getRoute(Entity entityTransport, int direction, byte step) {

        return null;
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitTransportBase, GridTransport, TransportDestination> adjDuct, byte side, byte oppositeSide) {

        return true;
    }

    @Override
    public boolean openGui(Player player) {

        if (Utils.isClientWorld(world())) {
            return true;
        }
        link(player);
        return true;
    }

    /**
     * Follows the Long Range Viaduct lines next to this duct and links each to the Linking Viaduct at its far end.
     * Progress is reported to the player as 1.12 did.
     */
    public void link(@Nullable Player player) {

        Level world = world();
        boolean anyLine = false;
        for (byte i = 0; i < 6; i++) {
            rangePos[i] = null;

            BlockEntity adjTileEntitySafe = parent.getAdjacentTileEntity(i);
            DuctUnitTransportBase duct = IDuctHolder.getTokenFromTile(adjTileEntitySafe, DuctToken.TRANSPORT);

            if (duct == null || !duct.isLongRange()) {
                continue;
            }
            anyLine = true;
            message(player, "Searching on side - " + Direction.from3DDataValue(i).getSerializedName());

            DuctUnitTransportLongRange travel = (DuctUnitTransportLongRange) duct;
            DuctUnitTransportLinking finalDest = null;

            int dist = 0;
            byte d = travel.nextDirection(i);

            BlockPos pos = travel.pos();

            while (d != -1) {
                pos = pos.relative(Direction.from3DDataValue(d));

                // 1.12 loaded the chunks beside the line as it searched.
                for (int j = 2; j < 6; j++) {
                    world.getChunkAt(pos.relative(Direction.from3DDataValue(j)));
                }
                DuctUnitTransportBase side = IDuctHolder.getTokenFromTile(world.getBlockEntity(pos), DuctToken.TRANSPORT);

                if (side == null) {
                    break;
                } else if (side.isCrossover()) {
                    finalDest = ((DuctUnitTransportLinking) side);
                    break;
                } else if (side.isLongRange()) {
                    travel = (DuctUnitTransportLongRange) side;
                } else {
                    break;
                }
                travel.onNeighborBlockChange();
                d = travel.nextDirection(d);
                dist++;
            }
            if (finalDest != null) {
                message(player, "Linked to -  (" + finalDest.x() + ", " + finalDest.y() + ", " + finalDest.z() + ")");
                finalDest.rangePos[d ^ 1] = new SidedBlockPos(pos(), Direction.from3DDataValue(i).getOpposite());
                rangePos[i] = new SidedBlockPos(finalDest.pos(), Direction.from3DDataValue(d));
                parent.setChanged();
                finalDest.parent.setChanged();

                if (grid != null) {
                    grid.destroyAndRecreate();
                }
                if (finalDest.grid != null && finalDest.grid != grid) {
                    finalDest.grid.destroyAndRecreate();
                }
                finalDest.parent.callBlockUpdate();
            } else {
                message(player, "Failed after " + dist + " blocks - (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")");
            }
        }
        if (!anyLine && player != null) {
            linkDimension(player);
        }
        parent.callBlockUpdate();
    }

    private static void message(@Nullable Player player, String text) {

        if (player != null) {
            player.sendSystemMessage(Component.literal(text));
        }
    }

    @Override
    public IGridTile getPhysicalConnectedSide(byte direction) {

        if (rangePos[direction] != null) {
            BlockEntity adjacentTileEntity = parent.getAdjacentTileEntity(direction);
            DuctUnitTransportBase ductUnitTransportBase = IDuctHolder.getTokenFromTile(adjacentTileEntity, DuctToken.TRANSPORT);

            if (ductUnitTransportBase instanceof DuctUnitTransportLongRange) {
                return ductUnitTransportBase;
            }
            return null;
        }
        IGridTile physicalConnectedSide = super.getPhysicalConnectedSide(direction);

        if (physicalConnectedSide instanceof DuctUnitTransportLongRange) {
            return null;
        }
        return physicalConnectedSide;
    }

    @Override
    public void advanceToNextTile(EntityTransport t) {

        if (rangePos[t.direction] == null) {
            t.advanceTile(this);
        } else {
            if (this.ductCache[t.direction] != null) {
                IGridTile newHome = this.getPhysicalConnectedSide(t.direction);
                if (!(newHome instanceof DuctUnitTransportLongRange longRange)) {
                    t.bouncePassenger(this);
                    return;
                }
                if (longRange.ductCache[(t.direction ^ 1)] != null) {
                    t.pos = longRange.pos();
                    t.oldDirection = t.direction;
                    t.direction = longRange.nextDirection(t.direction);
                    if (t.direction == -1) {
                        t.dropPassenger();
                    }
                } else {
                    t.reRoute = true;
                }
            } else if (this.tileCache[t.direction] != null) {
                t.dropPassenger();
            } else {
                t.bouncePassenger(this);
            }
        }
    }

    @Override
    public void advanceEntity(EntityTransport t) {

        // A traveller bound for the far side of a dimensional link charges here, then crosses (EntityTransport#tick).
        if (t.hasRemoteLeg() && t.progress < EntityTransport.DUCT_LENGTH2 && (t.progress + t.step) >= EntityTransport.DUCT_LENGTH2 && (t.myPath == null || !t.myPath.hasNextDirection())) {
            DuctUnitTransportLinking far = getDimensionalLink(true);
            if (far != null && far.world().dimension().equals(t.remoteLevel) && far.pos().equals(t.remotePos)) {
                t.progress = EntityTransport.DUCT_LENGTH2;
                t.pause = CHARGE_TIME;
                t.teleportPending = true;
                return;
            }
        }
        if (t.progress < EntityTransport.DUCT_LENGTH2 && (t.progress + t.step) >= EntityTransport.DUCT_LENGTH2) {
            if (ductCache[t.direction] != null && rangePos[t.direction] != null) {
                t.progress = EntityTransport.DUCT_LENGTH2;
                t.pause = CHARGE_TIME;
            }
        }
        super.advanceEntity(t);
    }

    @Override
    public boolean advanceEntityClient(EntityTransport t) {

        if (t.progress < EntityTransport.DUCT_LENGTH2 && (t.progress + t.step) >= EntityTransport.DUCT_LENGTH2) {
            if (ductCache[t.direction] != null && rangePos[t.direction] != null) {
                t.progress = EntityTransport.DUCT_LENGTH2;
                t.pause = CHARGE_TIME;
                return true;
            }
        }
        return super.advanceEntityClient(t);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {

        super.readFromNBT(nbt);

        for (byte i = 0; i < 6; i++) {
            if (nbt.contains("crossover" + i, Tag.TAG_COMPOUND)) {
                CompoundTag tag = nbt.getCompound("crossover" + i);
                rangePos[i] = new SidedBlockPos(tag);
            }
        }
        dimensionalLink = null;
        if (nbt.contains("DimensionalLink", Tag.TAG_COMPOUND)) {
            CompoundTag tag = nbt.getCompound("DimensionalLink");
            dimensionalLink = GlobalPos.of(ResourceKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(tag.getString("dim"))), new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")));
        }
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {

        super.writeToNBT(nbt);

        for (int i = 0; i < 6; i++) {
            if (rangePos[i] != null) {
                CompoundTag tag = new CompoundTag();
                rangePos[i].writeToNBT(tag);
                nbt.put("crossover" + i, tag);
            }
        }
        if (dimensionalLink != null) {
            CompoundTag tag = new CompoundTag();
            tag.putString("dim", dimensionalLink.dimension().location().toString());
            tag.putInt("x", dimensionalLink.pos().getX());
            tag.putInt("y", dimensionalLink.pos().getY());
            tag.putInt("z", dimensionalLink.pos().getZ());
            nbt.put("DimensionalLink", tag);
        }
        return nbt;
    }

    @Override
    public void writeToTilePacket(FriendlyByteBuf packet) {

        int rangeMask = 0;

        for (byte i = 0; i < 6; i++) {
            if (rangePos[i] != null) {
                rangeMask = rangeMask | (1 << i);
            }
        }
        packet.writeInt(rangeMask);
    }

    @Override
    public void handleTilePacket(FriendlyByteBuf payload) {

        int rangeMask = payload.readInt();

        for (int i = 0; i < rangePos.length; i++) {
            // 1.12 only ever set the client values; links removed on the server stayed on the client.
            rangePos[i] = (rangeMask & (1 << i)) != 0 ? clientValue : null;
        }
    }

    @Override
    public int getWeight() {

        return super.getWeight() * 100;
    }

    @Override
    public GridTransport createGrid() {

        return new GridTransport(world());
    }

    @Nullable
    @Override
    public TransportDestination cacheTile(@Nonnull BlockEntity tile, byte side) {

        return null;
    }

    @Override
    public DuctUnitTransportBase getCachedTile(byte side) {

        if (ductCache[side] != null && ductCache[side].isLongRange()) {
            return null;
        }
        return super.getCachedTile(side);
    }

    @SuppressWarnings ("unchecked")
    public RouteCache<DuctUnitTransportBase, GridTransport> getCache(boolean urgent) {

        assert grid != null;
        return urgent ? grid.getRoutesFromOutput(this) : grid.getRoutesFromOutputNonUrgent(this);
    }

    @Override
    public int getMaxRange() {

        return Integer.MAX_VALUE;
    }

    @Override
    public byte getStuffedSide() {

        for (byte i = 0; i < 6; i++) {
            if (isOutput(i)) {
                return i;
            }
        }
        return 0;
    }

    @Nonnull
    @Override
    protected BlockDuct.ConnectionType getConnectionTypeDuct(DuctUnitTransportBase duct, int side) {

        if (rangePos[side] == null && duct.isLongRange()) {
            return BlockDuct.ConnectionType.TILE_CONNECTION;
        }
        return super.getConnectionTypeDuct(duct, side);
    }

    @Nonnull
    @Override
    public Collection<BlockPos> getAdditionalImportantPositions() {

        ImmutableList.Builder<BlockPos> builder = ImmutableList.builder();
        for (SidedBlockPos sidedBlockPos : rangePos) {
            // 1.12 added the empty sides too, which failed; only linked sides matter.
            if (sidedBlockPos != null) {
                builder.add(sidedBlockPos.pos);
            }
        }
        return builder.build();
    }

    public static class SidedBlockPos {

        public static final SidedBlockPos ORIGIN = new SidedBlockPos(BlockPos.ZERO, Direction.DOWN);
        @Nonnull
        final BlockPos pos;
        @Nonnull
        final Direction side;

        public SidedBlockPos(@Nonnull BlockPos pos, @Nonnull Direction side) {

            this.pos = pos;
            this.side = side;
        }

        public SidedBlockPos(CompoundTag tag) {

            this(new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")), Direction.from3DDataValue(tag.getInt("s")));
        }

        public void writeToNBT(CompoundTag tag) {

            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            tag.putInt("s", side.ordinal());
        }

    }

}
