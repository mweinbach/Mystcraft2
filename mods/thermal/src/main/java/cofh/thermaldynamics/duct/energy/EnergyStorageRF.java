package cofh.thermaldynamics.duct.energy;

/**
 * The Redstone Flux {@code EnergyStorage} implementation (CoFH RedstoneFlux API 1.12) that 1.12's energy grids used:
 * a capacity with separate receive and extract limits.
 */
public class EnergyStorageRF {

    protected int energy;
    protected int capacity;
    protected int maxReceive;
    protected int maxExtract;

    public EnergyStorageRF(int capacity, int maxTransfer) {

        this(capacity, maxTransfer, maxTransfer);
    }

    public EnergyStorageRF(int capacity, int maxReceive, int maxExtract) {

        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    public EnergyStorageRF setCapacity(int capacity) {

        this.capacity = capacity;
        if (energy > capacity) {
            energy = capacity;
        }
        return this;
    }

    public EnergyStorageRF setMaxExtract(int maxExtract) {

        this.maxExtract = maxExtract;
        return this;
    }

    public int getMaxExtract() {

        return maxExtract;
    }

    public void setEnergyStored(int energy) {

        this.energy = Math.max(0, Math.min(energy, capacity));
    }

    public void modifyEnergyStored(int energy) {

        setEnergyStored(this.energy + energy);
    }

    public int receiveEnergy(int maxReceive, boolean simulate) {

        int energyReceived = Math.min(capacity - energy, Math.min(this.maxReceive, maxReceive));
        if (!simulate) {
            energy += energyReceived;
        }
        return energyReceived;
    }

    public int extractEnergy(int maxExtract, boolean simulate) {

        int energyExtracted = Math.min(energy, Math.min(this.maxExtract, maxExtract));
        if (!simulate) {
            energy -= energyExtracted;
        }
        return energyExtracted;
    }

    public int getEnergyStored() {

        return energy;
    }

    public int getMaxEnergyStored() {

        return capacity;
    }

}
