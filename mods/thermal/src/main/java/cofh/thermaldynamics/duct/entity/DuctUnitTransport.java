package cofh.thermaldynamics.duct.entity;

import cofh.lib.util.Utils;
import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.gui.DirectoryEntry;
import cofh.thermaldynamics.gui.TDMenus;
import cofh.thermaldynamics.gui.container.ContainerTransport;
import cofh.thermaldynamics.gui.container.ContainerTransportConfig;
import cofh.thermaldynamics.multiblock.IGridTileRoute;
import cofh.thermaldynamics.multiblock.Route;
import cofh.thermaldynamics.multiblock.RouteCache;
import cofh.thermaldynamics.network.PacketTileInfo;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The Viaduct. Sides set to {@link ConnectionType#FORCED} with a wrench (one per duct) are the network's end points:
 * using such a duct opens the destination directory, and travellers are dropped out of the forced side when they
 * arrive. Ported from Thermal Dynamics 1.12.
 */
public class DuctUnitTransport extends DuctUnitTransportBase {

    public final static int NETWORK_REQUEST = 0;
    public final static int NETWORK_SETOUTPUTDATA = 1;
    public final static int NETWORK_LIST = 2;
    public final static int NETWORK_CONFIG = 3;

    /** Travel speed of players sent from the directory (1.12: 50 progress per tick, half a duct). */
    public static final byte SPEED = 50;

    private static final OutputData BLANK_NAME = new OutputData();
    public OutputData data = BLANK_NAME;

    public DuctUnitTransport(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    protected void handleTileSideUpdate(@Nullable BlockEntity tile, @Nullable IDuctHolder holder, byte side, @Nonnull ConnectionType type, byte oppositeSide) {

        super.handleTileSideUpdate(tile, holder, side, type, oppositeSide);

        if (type == ConnectionType.FORCED) {
            ductCache[side] = null;
            nodeMask |= (1 << side);
        }
    }

    @Override
    public boolean onWrench(Player player, int side) {

        if (ductCache[side] == null) {
            if (parent.getConnectionType(side) == ConnectionType.FORCED) {
                parent.setConnectionType(side, ConnectionType.NORMAL);
            } else {
                parent.setConnectionType(side, ConnectionType.FORCED);

                for (int j = 0; j < 6; j++) {
                    if (side != j && parent.getConnectionType(j) == ConnectionType.FORCED) {
                        parent.setConnectionType(j, ConnectionType.NORMAL);
                    }
                }
            }
            onNeighborBlockChange();
            return true;
        }
        return false;
    }

    @Nonnull
    @Override
    public BlockDuct.ConnectionType getRenderConnectionType(int side) {

        if (parent.getConnectionType(side) == ConnectionType.FORCED) {
            return BlockDuct.ConnectionType.TILE_CONNECTION;
        }
        return super.getRenderConnectionType(side);
    }

    @Override
    public boolean openGui(Player player) {

        if (grid == null) {
            return false;
        }
        if (Utils.isClientWorld(world())) {
            return true;
        }
        onNeighborBlockChange();

        for (int i = 0; i < 6; i++) {
            if (parent.getConnectionType(i) == ConnectionType.FORCED) {
                if (ductCache[i] != null) {
                    continue;
                }
                if (player instanceof ServerPlayer serverPlayer) {
                    sendTilePacket(serverPlayer);
                    TDMenus.open(serverPlayer, this);
                }
                return true;
            }
        }
        return false;
    }

    /** 1.12's {@code IConfigGui#openConfigGui}: the naming and icon menu. */
    public boolean openConfigGui(Player player) {

        if (Utils.isClientWorld(world())) {
            return true;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            sendTilePacket(serverPlayer);
            return TDMenus.openConfig(serverPlayer, this);
        }
        return false;
    }

    private void sendTilePacket(ServerPlayer player) {

        var packet = parent.getUpdatePacket();
        if (packet != null) {
            player.connection.send(packet);
        }
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {

        super.writeToNBT(nbt);

        if (data != BLANK_NAME) {
            data.write(nbt);
        }
        return nbt;
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {

        super.readFromNBT(nbt);
        data = OutputData.read(nbt);
    }

    @Override
    public void writeToTilePacket(FriendlyByteBuf packet) {

        if (data != BLANK_NAME) {
            packet.writeBoolean(true);
            data.addToPacket(packet);
        } else {
            packet.writeBoolean(false);
        }
    }

    @Override
    public void handleTilePacket(FriendlyByteBuf payload) {

        super.handleTilePacket(payload);

        if (payload.readBoolean()) {
            if (data == BLANK_NAME) {
                data = new OutputData();
            }
            data.readPacket(payload);
        } else {
            data = BLANK_NAME;
        }
    }

    @Override
    public void handleInfoPacket(FriendlyByteBuf payload, boolean isServer, Player thePlayer) {

        byte type = payload.readByte();

        if (type == NETWORK_REQUEST && isServer) {
            int x = payload.readInt();
            int y = payload.readInt();
            int z = payload.readInt();
            // The destination's dimension (not in 1.12, which had no dimensional links).
            ResourceKey<Level> dimension = ResourceKey.create(Registry.DIMENSION_REGISTRY, payload.readResourceLocation());
            // Only from this duct's open directory (1.12 accepted the request from anywhere).
            if (thePlayer.containerMenu instanceof ContainerTransport transport && transport.transportDuct == this) {
                sendEntityToDest(thePlayer, x, y, z, dimension);
            }
        } else if (type == NETWORK_SETOUTPUTDATA && isServer) {
            if (!(thePlayer.containerMenu instanceof ContainerTransportConfig config) || config.transportDuct != this) {
                return;
            }
            if (data == BLANK_NAME) {
                data = new OutputData();
            }
            data.loadConfigData(payload);
            parent.setChanged();
            if (grid != null) {
                grid.onMajorGridChange();
            }
        } else if (type == NETWORK_LIST && !isServer) {
            if (thePlayer == null || !(thePlayer.containerMenu instanceof ContainerTransport transport)) {
                return;
            }
            transport.setEntry(new DirectoryEntry(payload));
            ArrayList<DirectoryEntry> entries = new ArrayList<>();

            int size = payload.readShort();
            for (int i = 0; i < size; i++) {
                entries.add(new DirectoryEntry(payload));
            }
            transport.setDirectory(entries);
        } else if (type == NETWORK_CONFIG && isServer) {
            if (thePlayer.containerMenu instanceof ContainerTransport transport && transport.transportDuct == this) {
                openConfigGui(thePlayer);
            }
        }
    }

    public void setName(String name) {

        if (!name.equals(this.data.name)) {
            if (data == BLANK_NAME) {
                data = new OutputData();
            }
            this.data.name = name;
            sendOutputDataConfigPacket();
        }
    }

    public void setIcon(ItemStack stack) {

        if (data == BLANK_NAME) {
            this.data = new OutputData();
        }
        this.data.item = stack;
        if (Utils.isServerWorld(world())) {
            parent.setChanged();
        }
        sendOutputDataConfigPacket();
    }

    public void sendOutputDataConfigPacket() {

        if (Utils.isClientWorld(world())) {
            PacketTileInfo myPayload = newPacketTileInfo();
            myPayload.writeByte(NETWORK_SETOUTPUTDATA);
            data.saveConfigData(myPayload);
            myPayload.sendToServer();
        }
    }

    public void sendRequest(DirectoryEntry entry) {

        PacketTileInfo myPayload = newPacketTileInfo();
        myPayload.writeByte(NETWORK_REQUEST);
        myPayload.writeInt(entry.x);
        myPayload.writeInt(entry.y);
        myPayload.writeInt(entry.z);
        myPayload.payload().writeResourceLocation(entry.dimension);
        myPayload.sendToServer();
    }

    public void sendConfigRequest() {

        PacketTileInfo myPayload = newPacketTileInfo();
        myPayload.writeByte(NETWORK_CONFIG);
        myPayload.sendToServer();
    }

    /**
     * The destinations reachable from this end point: every other end point Viaduct of the grid.
     */
    public List<DirectoryEntry> getDirectory() {

        List<Route<DuctUnitTransportBase, GridTransport>> outputRoutes = getCache().outputRoutes;
        List<DirectoryEntry> entries = new ArrayList<>(outputRoutes.size());

        for (Route<DuctUnitTransportBase, GridTransport> outputRoute : outputRoutes) {
            if (outputRoute.endPoint.isOutput() && outputRoute.endPoint != this && outputRoute.endPoint instanceof DuctUnitTransport endPoint) {
                entries.add(DirectoryEntry.of(endPoint));
            }
        }
        // End points beyond the network's dimensional links (the far chunk is loaded to list them).
        for (Route<DuctUnitTransportBase, GridTransport> outputRoute : outputRoutes) {
            if (outputRoute.endPoint instanceof DuctUnitTransportLinking linking) {
                DuctUnitTransportLinking far = linking.getDimensionalLink(true);
                if (far == null || far.getGrid() == null) {
                    continue;
                }
                for (Route<DuctUnitTransportBase, GridTransport> farRoute : far.getCache(true).outputRoutes) {
                    if (farRoute.endPoint.isOutput() && farRoute.endPoint instanceof DuctUnitTransport endPoint) {
                        entries.add(DirectoryEntry.of(endPoint));
                    }
                }
            }
        }
        return entries;
    }

    public PacketTileInfo getDirectoryPacket() {

        PacketTileInfo myPayload = newPacketTileInfo();
        myPayload.writeByte(NETWORK_LIST);

        List<DirectoryEntry> entries = getDirectory();
        DirectoryEntry.of(this).write(myPayload.payload());
        myPayload.writeShort(entries.size());

        for (DirectoryEntry entry : entries) {
            entry.write(myPayload.payload());
        }
        return myPayload;
    }

    public boolean sendPlayerToDest(Player player, int x, int y, int z) {

        return sendEntityToDest(player, x, y, z, world().dimension());
    }

    /**
     * Sends a traveller to the end point at x, y, z of {@code dimension}: along this network, or to one of its
     * dimensionally linked Linking Viaducts and on through the far network.
     */
    public boolean sendEntityToDest(Entity entity, int x, int y, int z, ResourceKey<Level> dimension) {

        if (grid == null) {
            return false;
        }
        boolean local = world().dimension().equals(dimension);
        for (Route<DuctUnitTransportBase, GridTransport> outputRoute : getCache().outputRoutes) {
            IGridTileRoute<DuctUnitTransportBase, GridTransport> endPoint = outputRoute.endPoint;

            if (local) {
                if (endPoint instanceof DuctUnitTransport && endPoint.x() == x && endPoint.y() == y && endPoint.z() == z) {
                    Route route = outputRoute.copy();
                    route.pathDirections.add(endPoint.getStuffedSide());
                    start(entity, new EntityTransport(this, route, (byte) (getStuffedSide() ^ 1), SPEED));
                    return true;
                }
            } else if (endPoint instanceof DuctUnitTransportLinking linking) {
                DuctUnitTransportLinking far = linking.getDimensionalLink(true);
                if (far == null || far.getGrid() == null || !far.world().dimension().equals(dimension)) {
                    continue;
                }
                for (Route<DuctUnitTransportBase, GridTransport> farRoute : far.getCache(true).outputRoutes) {
                    IGridTileRoute<DuctUnitTransportBase, GridTransport> farEnd = farRoute.endPoint;
                    if (farEnd instanceof DuctUnitTransport && farEnd.x() == x && farEnd.y() == y && farEnd.z() == z) {
                        Route remote = farRoute.copy();
                        remote.pathDirections.add(farEnd.getStuffedSide());
                        Route route = outputRoute.copy();
                        if (!route.hasNextDirection()) {
                            continue;
                        }
                        EntityTransport transport = new EntityTransport(this, route, (byte) (getStuffedSide() ^ 1), SPEED);
                        transport.setRemoteLeg(dimension, far.pos(), remote);
                        start(entity, transport);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void start(Entity entity, EntityTransport transport) {

        transport.start(entity);

        if (entity instanceof Player player && player.containerMenu instanceof ContainerTransport) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.closeContainer();
            } else {
                player.containerMenu = player.inventoryMenu;
            }
        }
    }

    @Override
    public boolean isRoutable() {

        return true;
    }

    @Override
    public boolean isCrossover() {

        return false;
    }

    @Override
    public GridTransport createGrid() {

        return new GridTransport(world());
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitTransportBase, GridTransport, TransportDestination> adjDuct, byte side, byte oppositeSide) {

        return parent.getConnectionType(side) != ConnectionType.FORCED && adjDuct.cast().isRoutable();
    }

    @Nullable
    @Override
    public TransportDestination cacheTile(@Nonnull BlockEntity tile, byte side) {

        return null;
    }

    public RouteCache<DuctUnitTransportBase, GridTransport> getCache() {

        return getCache(true);
    }

    @SuppressWarnings ("unchecked")
    public RouteCache<DuctUnitTransportBase, GridTransport> getCache(boolean urgent) {

        assert grid != null;
        return urgent ? grid.getRoutesFromOutput(this) : grid.getRoutesFromOutputNonUrgent(this);
    }

    @Override
    public Route getRoute(Entity entity, int side, byte speed) {

        if (entity == null || entity.isRemoved() || grid == null) {
            return null;
        }
        for (Route<DuctUnitTransportBase, GridTransport> outputRoute : getCache().outputRoutes) {
            // Dimensionally linked Linking Viaducts are end points too, but not places to bounce to.
            if (outputRoute.endPoint == this || !outputRoute.endPoint.isOutput() || !(outputRoute.endPoint instanceof DuctUnitTransport)) {
                continue;
            }
            Route route = outputRoute.copy();
            byte outSide = outputRoute.endPoint.getStuffedSide();
            route.pathDirections.add(outSide);
            return route;
        }
        return null;
    }

    public EntityTransport findRoute(Entity entity, int side, byte speed) {

        Route route = getRoute(entity, side, speed);
        return route != null ? new EntityTransport(this, route, (byte) side, speed) : null;
    }

    @Override
    public int getMaxRange() {

        return Integer.MAX_VALUE;
    }

    @Override
    public byte getStuffedSide() {

        for (byte i = 0; i < 6; i++) {
            if (parent.getConnectionType(i) == ConnectionType.FORCED) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public void advanceToNextTile(EntityTransport t) {

        t.advanceTile(this);
    }

    /**
     * The end point's name and icon, shown in the directory.
     */
    public static class OutputData {

        public String name = "";
        public ItemStack item = ItemStack.EMPTY;

        public void write(CompoundTag nbt) {

            if (!"".equals(name)) {
                nbt.putString("DestinationName", name);
            }
            if (!item.isEmpty()) {
                nbt.put("DestinationIcon", item.save(new CompoundTag()));
            }
        }

        public static OutputData read(CompoundTag nbt) {

            if (!nbt.contains("DestinationName") && !nbt.contains("DestinationIcon")) {
                return BLANK_NAME;
            }
            OutputData outputData = new OutputData();
            outputData.name = nbt.getString("DestinationName");
            outputData.item = ItemStack.of(nbt.getCompound("DestinationIcon"));
            return outputData;
        }

        public void addToPacket(FriendlyByteBuf packet) {

            packet.writeUtf(name);
            packet.writeItem(item);
        }

        public void readPacket(FriendlyByteBuf payload) {

            name = payload.readUtf();
            item = payload.readItem();
        }

        public void loadConfigData(FriendlyByteBuf payload) {

            String prevName = name;
            ItemStack prevItem = item.copy();
            try {
                name = payload.readUtf(64);
                item = payload.readItem();
            } catch (RuntimeException error) {
                name = prevName;
                item = prevItem;
            }
        }

        public void saveConfigData(PacketTileInfo payload) {

            payload.writeUtf(name);
            payload.writeItem(item);
        }

    }

}
