package cofh.thermaldynamics.duct.entity;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import cofh.thermaldynamics.multiblock.Route;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The Long Range Viaduct: a single unbranched line between two Linking Viaducts. It forms no grid of its own;
 * travellers move along it at twice their speed. Ported from Thermal Dynamics 1.12.
 */
public class DuctUnitTransportLongRange extends DuctUnitTransportBase {

    public DuctUnitTransportLongRange(TileGrid parent, Duct duct) {

        super(parent, duct);
    }

    @Override
    public GridTransport createGrid() {

        return null;
    }

    @Override
    public void formGrid() {

        onNeighborBlockChange();

        for (byte i = 0; i < 6; i++) {
            if (ductCache[i] instanceof DuctUnitTransportLongRange) {
                ductCache[i].onNeighborBlockChange();
            }
        }
    }

    @Override
    public boolean isValidForForming() {

        return false;
    }

    /**
     * The only other connected side apart from the one travelled in from ({@code k}), or -1 at a branch or a dead
     * end.
     */
    public byte nextDirection(byte k) {

        byte dir = -1;
        for (int i = 0; i < 6; i++) {
            if (k == (i ^ 1)) {
                continue;
            }
            if (ductCache[i] != null) {
                if (dir != -1) {
                    return -1;
                }
                dir = (byte) i;
            }
        }
        return dir;
    }

    @Override
    public void advanceEntity(EntityTransport t) {

        int v = t.progress;
        v += t.step * 2;
        t.progress = v % EntityTransport.DUCT_LENGTH;

        if (v >= EntityTransport.DUCT_LENGTH) {
            if (ductCache[t.direction] != null) {
                DuctUnitTransportBase newHome = getConnectedSide(t.direction);
                newHome.onNeighborBlockChange();

                if (newHome.ductCache[t.direction ^ 1] != null) {
                    t.pos = newHome.pos();
                    t.oldDirection = t.direction;

                    if (newHome instanceof DuctUnitTransportLongRange lr) {
                        t.direction = lr.nextDirection(t.direction);

                        if (t.direction == -1) {
                            t.dropPassenger();
                        }
                    } else if (t.myPath != null) {
                        if (t.myPath.hasNextDirection()) {
                            t.direction = t.myPath.getNextDirection();
                        } else {
                            t.reRoute = true;
                        }
                    }
                }
            } else {
                t.dropPassenger();
            }
        } else if (t.progress >= EntityTransport.DUCT_LENGTH2 && t.progress - t.step < EntityTransport.DUCT_LENGTH2) {
            if (ductCache[t.direction] == null) {
                t.dropPassenger();
            }
        }
    }

    @Override
    public boolean advanceEntityClient(EntityTransport t) {

        int v = t.progress;
        v += t.step + (t.step);
        t.progress = v % EntityTransport.DUCT_LENGTH;

        if (v >= EntityTransport.DUCT_LENGTH) {
            return !t.trySimpleAdvance();
        }
        return false;
    }

    @Override
    public boolean isRoutable() {

        return false;
    }

    @Override
    public boolean isCrossover() {

        return false;
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitTransportBase, GridTransport, TransportDestination> adjDuct, byte side, byte oppositeSide) {

        return adjDuct.cast().isLongRange() || adjDuct.cast().isCrossover();
    }

    @Nullable
    @Override
    public TransportDestination cacheTile(@Nonnull BlockEntity tile, byte side) {

        return null;
    }

    @Override
    public boolean hasTooManyConnections() {

        int i = 0;
        for (DuctUnitTransportBase ductUnitTransportBase : ductCache) {
            if (ductUnitTransportBase != null) {
                i++;
                if (i > 2) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Route getRoute(Entity entityTransport, int direction, byte step) {

        return null;
    }

    @Nonnull
    @Override
    protected BlockDuct.ConnectionType getConnectionTypeDuct(DuctUnitTransportBase duct, int side) {

        if (hasTooManyConnections() || duct.hasTooManyConnections()) {
            return BlockDuct.ConnectionType.NONE;
        }
        return super.getConnectionTypeDuct(duct, side);
    }

}
