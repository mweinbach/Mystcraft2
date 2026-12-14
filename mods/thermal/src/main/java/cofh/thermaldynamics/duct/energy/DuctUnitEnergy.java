package cofh.thermaldynamics.duct.energy;

import cofh.lib.transfer.FabricTransfer;
import cofh.lib.transfer.IEnergyStorage;
import cofh.thermaldynamics.duct.ConnectionType;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.IDuctHolder;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Energy part of a duct (Fluxducts, and the energy layer of Signalum-plated item and fluid ducts). Ported from Thermal
 * Dynamics 1.12; neighbours are reached as CoFH {@link IEnergyStorage}s, which {@link FabricTransfer} bridges to Team
 * Reborn Energy (1 RF = 1 E).
 */
public class DuctUnitEnergy extends DuctUnit<DuctUnitEnergy, GridEnergy, DuctUnitEnergy.Cache> implements IEnergyStorage {

    public int energyForGrid = 0;
    public int lastStoredValue = 0;
    byte internalSideCounter;
    private final int transferLimit;
    private final int capacity;

    public DuctUnitEnergy(TileGrid parent, Duct duct, int transferLimit, int capacity) {

        super(parent, duct);
        this.transferLimit = transferLimit;
        this.capacity = capacity;
    }

    public DuctUnitEnergy(TileGrid parent, Duct duct) {

        super(parent, duct);
        transferLimit = GridEnergy.XFER[duct.type];
        capacity = GridEnergy.CAPACITY[duct.type];
    }

    @Override
    protected Cache[] createTileCache() {

        return new Cache[6];
    }

    @Override
    protected DuctUnitEnergy[] createDuctCache() {

        return new DuctUnitEnergy[6];
    }

    @Nonnull
    @Override
    public DuctToken<DuctUnitEnergy, GridEnergy, Cache> getToken() {

        return DuctToken.ENERGY;
    }

    @Override
    public GridEnergy createGrid() {

        return new GridEnergy(world(), getTransferLimit(), getCapacity());
    }

    @Override
    protected void handleTileSideUpdate(@Nullable BlockEntity tile, @Nullable IDuctHolder holder, byte side, @Nonnull ConnectionType type, byte oppositeSide) {

        nodeMask &= ~(1 << side);
        inputMask &= ~(1 << side);
        setSideToNone(side);

        if (tile == null || !type.allowEnergy) {
            if (isInputTile(tile, side)) {
                inputMask |= (1 << side);
                nodeMask |= (1 << side);
            }
            return;
        }
        if (holder != null && !holder.isSideBlocked(oppositeSide)) {
            DuctUnit<DuctUnitEnergy, GridEnergy, Cache> adjDuct = holder.getDuct(getToken());
            if (adjDuct != null && canConnectToOtherDuct(adjDuct, side, oppositeSide) && adjDuct.canConnectToOtherDuct(this, oppositeSide, side)) {
                ductCache[side] = adjDuct.cast();
                return;
            }
        }
        loadSignificantCache(tile, side);
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitEnergy, GridEnergy, Cache> adjDuct, byte side, byte oppositeSide) {

        return getTransferLimit() == adjDuct.cast().getTransferLimit();
    }

    /**
     * 1.12 cached RF receivers and providers, Forge energy capabilities and other ducts (whatever their connection
     * state). Here every neighbour is a CoFH {@link IEnergyStorage}: Thermal block entities directly, other mods'
     * through Team Reborn Energy. Ducts of another energy tier are cached as their energy unit, so the side's
     * connection state is checked when energy is sent, as 1.12's {@code canConnectEnergy} did.
     */
    @Override
    @Nullable
    public Cache cacheTile(@Nonnull BlockEntity tile, byte side) {

        Direction facing = Direction.from3DDataValue(side ^ 1);
        if (tile instanceof TileGrid grid) {
            DuctUnitEnergy other = grid.getDuct(DuctToken.ENERGY);
            if (other != null) {
                return new Cache(other, grid, facing);
            }
        }
        IEnergyStorage storage = FabricTransfer.getEnergyStorage(tile, facing);
        if (storage != null) {
            return new Cache(storage, null, facing);
        }
        return null;
    }

    @Override
    public boolean tickPass(int pass) {

        return super.tickPass(pass) && sendEnergy();
    }

    public boolean sendEnergy() {

        int power = this.grid.getSendableEnergy();
        int usedPower = transmitEnergy(power, false);
        this.grid.useEnergy(usedPower);
        return true;
    }

    public int getEnergyForGrid() {

        return energyForGrid;
    }

    public void setEnergyForGrid(int energy) {

        energyForGrid = energy;
    }

    public int transmitEnergy(int energy, boolean simulate) {

        int usedEnergy = 0;

        for (byte i = this.internalSideCounter; i < 6 && usedEnergy < energy; i++) {
            if (tileCache[i] != null) {
                Cache receiver = tileCache[i];
                if (receiver.canConnectEnergy()) {
                    usedEnergy += sendEnergy(receiver, energy - usedEnergy, i, simulate);
                }
                if (!simulate && usedEnergy >= energy) {
                    internalSideCounter = tickInternalSideCounter(i + 1);
                    break;
                }
            }
        }
        for (byte i = 0; i < this.internalSideCounter && usedEnergy < energy; i++) {
            if (tileCache[i] != null) {
                Cache receiver = tileCache[i];
                if (receiver.canConnectEnergy()) {
                    usedEnergy += sendEnergy(receiver, energy - usedEnergy, i, simulate);
                }
                if (!simulate && usedEnergy >= energy) {
                    internalSideCounter = tickInternalSideCounter(i + 1);
                    break;
                }
            }
        }
        return usedEnergy;
    }

    public int getTransferLimit() {

        return transferLimit;
    }

    public int getCapacity() {

        return capacity;
    }

    protected int sendEnergy(Cache receiver, int maxReceive, byte side, boolean simulate) {

        return receiver.receiveEnergy(maxReceive, simulate);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {

        super.readFromNBT(nbt);
        energyForGrid = nbt.getInt("Energy");
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {

        super.writeToNBT(nbt);

        if (grid != null) {
            if (isNode()) {
                lastStoredValue = grid.getNodeShare(this);
                nbt.putInt("Energy", lastStoredValue);
            }
        } else if (energyForGrid > 0) {
            nbt.putInt("Energy", energyForGrid);
        } else {
            energyForGrid = 0;
        }
        return nbt;
    }

    /* IEnergyStorage */
    @Override
    public boolean canExtract() {

        return false;
    }

    @Override
    public boolean canReceive() {

        return true;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {

        return grid != null ? grid.receiveEnergy(maxReceive, simulate) : 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {

        return 0;
    }

    @Override
    public int getEnergyStored() {

        return grid != null ? grid.myStorage.getEnergyStored() : 0;
    }

    @Override
    public int getMaxEnergyStored() {

        return grid != null ? grid.myStorage.getMaxEnergyStored() : 0;
    }

    /* HANDLERS */
    @Nullable
    @Override
    public IEnergyStorage getEnergyStorage(Direction facing) {

        return this;
    }

    /* CACHE CLASS */

    /**
     * A neighbouring energy handler. {@code duct} is set for another duct, whose connection on {@code face} decides
     * whether it accepts energy.
     */
    public static class Cache {

        public final IEnergyStorage storage;
        @Nullable
        public final TileGrid duct;
        public final Direction face;

        public Cache(IEnergyStorage storage, @Nullable TileGrid duct, Direction face) {

            this.storage = storage;
            this.duct = duct;
            this.face = face;
        }

        public boolean canConnectEnergy() {

            return duct == null || duct.getVisualConnectionType(face.ordinal()).renderDuct();
        }

        public int receiveEnergy(int maxReceive, boolean simulate) {

            return storage.canReceive() ? storage.receiveEnergy(maxReceive, simulate) : 0;
        }

        public int extractEnergy(int maxExtract, boolean simulate) {

            return storage.canExtract() ? storage.extractEnergy(maxExtract, simulate) : 0;
        }

        public int getEnergyStored() {

            return storage.getEnergyStored();
        }

        public int getMaxEnergyStored() {

            return storage.getMaxEnergyStored();
        }

        @Override
        public String toString() {

            return "Cache{" + storage + "}";
        }

    }

}
