package cofh.thermaldynamics.duct.light;

import cofh.thermaldynamics.duct.DuctUnitStructural;
import cofh.thermaldynamics.duct.GridStructural;
import cofh.thermaldynamics.duct.tiles.TileGridStructureBase;
import cofh.thermaldynamics.multiblock.IGridTile;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import com.google.common.collect.Iterables;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.HashSet;

/**
 * A network of Luxducts (1.12's {@code GridLight}, 1.7.10's {@code LightGrid}). The whole grid lights up when any of
 * its ducts is powered by a neighbouring block or when a Redstone Relay puts a signal on the structural network the
 * ducts belong to; clients are told with one {@link PacketLight} per change.
 * <p>
 * 1.12 left the relay check unfinished ({@code RedstoneControl rs = null; // TODO: Fix}): in 1.7.10 every grid had its
 * own redstone control, in 1.12 it moved to the structural grid. Here the grid reads the redstone control of the
 * structural grid its ducts share, as 1.7.10 read its own: any relay channel above 0 lights the grid.
 */
public class GridLight extends MultiBlockGrid<DuctUnitLight> {

    public HashSet<ChunkPos> chunks;
    public boolean upToDate = false;
    boolean lit = false;
    private boolean ductsLit = false;

    public GridLight(Level world) {

        super(world);
    }

    @Override
    public boolean canAddBlock(IGridTile aBlock) {

        return aBlock instanceof DuctUnitLight;
    }

    @Override
    public void onMajorGridChange() {

        super.onMajorGridChange();
        upToDate = false;
        chunks = null;
    }

    @Override
    public void onMinorGridChange() {

        super.onMinorGridChange();
        upToDate = false;
    }

    public boolean isLit() {

        return lit;
    }

    @Override
    public void tickGrid() {

        super.tickGrid();

        // As in 1.12, the ducts' own signals are re-read when one changes, and every 160 ticks.
        if (!upToDate || worldGrid.worldObj.getGameTime() % 160 == 0) {
            upToDate = true;
            ductsLit = false;
            for (DuctUnitLight lamp : Iterables.concat(nodeSet, idleSet)) {
                if (lamp.lit) {
                    ductsLit = true;
                    break;
                }
            }
        }
        boolean shouldBeLit = ductsLit || hasRelaySignal();

        // After a merge or split (chunks == null) the ducts may have changed grid, so their light is checked again.
        if (lit != shouldBeLit || chunks == null) {
            setLight(shouldBeLit);
        }
    }

    /** Whether a relay on the ducts' structural network carries a signal (1.12's {@code rs.shouldEmitLight()}). */
    boolean hasRelaySignal() {

        for (DuctUnitLight lamp : Iterables.concat(nodeSet, idleSet)) {
            if (lamp.parent instanceof TileGridStructureBase base) {
                DuctUnitStructural structural = base.getStructureUnitIfPresent();
                GridStructural grid = structural == null ? null : structural.getGrid();
                if (grid != null) {
                    return grid.rs != null && grid.rs.shouldEmitLight();
                }
            }
        }
        return false;
    }

    public void setLight(boolean lit) {

        this.lit = lit;

        if (chunks == null) {
            buildMap();
        }
        if (worldGrid.worldObj instanceof ServerLevel dimension) {
            PacketLight packet = new PacketLight(lit, this);
            int range = 64 + 16;
            for (ServerPlayer player : dimension.players()) {
                for (ChunkPos chunk : chunks) {
                    int dx = (chunk.x - (Mth.floor(player.getX()) >> 4)) * 16;
                    int dz = (chunk.z - (Mth.floor(player.getZ()) >> 4)) * 16;
                    if (dx * dx + dz * dz <= range * range) {
                        packet.sendToPlayer(player);
                        break;
                    }
                }
            }
            for (DuctUnitLight block : Iterables.concat(nodeSet, idleSet)) {
                block.checkLight();
            }
        }
    }

    public void buildMap() {

        chunks = new HashSet<>();
        for (DuctUnitLight iGridTile : Iterables.concat(nodeSet, idleSet)) {
            chunks.add(new ChunkPos(iGridTile.x() >> 4, iGridTile.z() >> 4));
        }
    }

}
