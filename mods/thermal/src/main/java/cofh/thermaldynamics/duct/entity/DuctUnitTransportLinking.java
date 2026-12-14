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
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;

/**
 * The Long Range Linking Viaduct (1.12's "crossover"): the end of a Long Range Viaduct line. Using it follows each
 * adjacent long range line and links it to the Linking Viaduct at its other end, which joins both Viaduct networks;
 * travellers pause to charge before taking a long range line. Ported from Thermal Dynamics 1.12.
 */
public class DuctUnitTransportLinking extends DuctUnitTransportBase {

    final static SidedBlockPos clientValue = SidedBlockPos.ORIGIN;
    public static byte CHARGE_TIME = 20;
    final SidedBlockPos[] rangePos = new SidedBlockPos[6];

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

    @Override
    public boolean isOutput() {

        return false;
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
        for (byte i = 0; i < 6; i++) {
            rangePos[i] = null;

            BlockEntity adjTileEntitySafe = parent.getAdjacentTileEntity(i);
            DuctUnitTransportBase duct = IDuctHolder.getTokenFromTile(adjTileEntitySafe, DuctToken.TRANSPORT);

            if (duct == null || !duct.isLongRange()) {
                continue;
            }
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
