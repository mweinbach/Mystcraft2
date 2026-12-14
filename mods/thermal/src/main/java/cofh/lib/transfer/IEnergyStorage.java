package cofh.lib.transfer;

/**
 * CoFH's internal Redstone Flux interface. At block and item boundaries {@link FabricTransfer} adapts it to and from
 * Team Reborn Energy, one RF per energy unit.
 */
public interface IEnergyStorage {

    int receiveEnergy(int maxReceive, boolean simulate);

    int extractEnergy(int maxExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();

}
