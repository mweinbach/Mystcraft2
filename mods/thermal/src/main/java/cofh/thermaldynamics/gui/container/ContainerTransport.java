package cofh.thermaldynamics.gui.container;

import cofh.core.inventory.container.ContainerCoFH;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.gui.DirectoryEntry;
import cofh.thermaldynamics.gui.TDContainers;
import cofh.thermaldynamics.multiblock.RouteCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Viaduct destination directory (1.12's {@code ContainerTransport}). It has no slots; the server sends the
 * directory as a duct information packet when the menu opens and whenever the network's routes change.
 */
public class ContainerTransport extends ContainerCoFH {

    @Nullable
    public final DuctUnitTransport transportDuct;
    @Nullable
    public DirectoryEntry directoryEntry;
    @Nullable
    public ArrayList<DirectoryEntry> directory;

    public final Comparator<DirectoryEntry> blockDist = (o1, o2) -> compareStrings(o1.name, o2.name);

    @Nullable
    private RouteCache<?, ?> cache;
    private boolean sent;
    private int ticks;
    @Nullable
    private List<DirectoryEntry> lastSent;
    boolean needsResort = false;

    public ContainerTransport(int windowId, Inventory inventory, @Nullable DuctUnitTransport transportDuct) {

        super(TDContainers.TRANSPORT, windowId, inventory, inventory.player);
        this.transportDuct = transportDuct;
    }

    public static ContainerTransport fromNetwork(int windowId, Inventory inventory, FriendlyByteBuf buffer) {

        return new ContainerTransport(windowId, inventory, readDuct(inventory.player.level, buffer));
    }

    public static void writeDuct(FriendlyByteBuf buffer, DuctUnitTransport duct) {

        buffer.writeBlockPos(duct.pos());
    }

    @Nullable
    static DuctUnitTransport readDuct(@Nullable Level level, FriendlyByteBuf buffer) {

        var pos = buffer.readBlockPos();
        if (level == null) {
            return null;
        }
        BlockEntity tile = level.getBlockEntity(pos);
        return tile instanceof TileGrid grid && grid.getDuct(DuctToken.TRANSPORT) instanceof DuctUnitTransport duct ? duct : null;
    }

    public int compareStrings(String name1, String name2) {

        return name1 == null ? name2 == null ? 0 : -1 : name2 == null ? 1 : name1.compareTo(name2);
    }

    public void setDirectory(ArrayList<DirectoryEntry> entries) {

        directory = entries;
        directory.sort(blockDist);
        needsResort = true;
    }

    public void setEntry(DirectoryEntry directoryEntry) {

        this.directoryEntry = directoryEntry;
    }

    @Override
    public void broadcastChanges() {

        super.broadcastChanges();

        if (transportDuct == null || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        // Also re-checked every second: entries beyond a dimensional link change without this network's routes changing.
        if (!sent || cache == null || cache.invalid || ++ticks % 20 == 0) {
            if (transportDuct.getGrid() == null) {
                cache = null;
            } else {
                cache = transportDuct.getCache();
                List<DirectoryEntry> directory = transportDuct.getDirectory();
                if (!sent || !sameEntries(directory, lastSent)) {
                    transportDuct.getDirectoryPacket().sendToPlayer(serverPlayer);
                    lastSent = directory;
                    sent = true;
                }
            }
        }
    }

    private static boolean sameEntries(List<DirectoryEntry> a, @Nullable List<DirectoryEntry> b) {

        if (b == null || a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).sameAs(b.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {

        if (transportDuct == null) {
            return false;
        }
        TileGrid tile = transportDuct.parent;
        return !tile.isRemoved() && (transportDuct.isOutput() || player.level.isClientSide) && tile.isUsable(player);
    }

    @Override
    protected int getMergeableSlotCount() {

        return 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {

        return ItemStack.EMPTY;
    }

}
