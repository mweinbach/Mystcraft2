package cofh.thermaldynamics.duct.energy;

import cofh.thermaldynamics.multiblock.IGridTile;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import cofh.thermaldynamics.multiblock.MultiBlockGridTracking;
import net.minecraft.world.level.Level;

public class GridEnergy extends MultiBlockGridTracking<DuctUnitEnergy> {

    public static final int XFER_BASE = 1000;
    public static final int XFER_MIN = 100;
    public static final int XFER_MAX = 10000;

    static final int[] BASE_CAPACITY = { 1 * 5, 4 * 5, 9 * 5, 16 * 5, 25 * 5, 0 };
    static final int[] BASE_XFER = { 1, 4, 9, 16, 25, 0 };
    public static int CAPACITY[] = new int[BASE_CAPACITY.length];
    public static int XFER[] = new int[BASE_XFER.length];
    public final EnergyStorageRF myStorage;
    private final int transferLimit;

    private final int capacity;
    private int currentEnergy = 0;
    private int extraEnergy = 0;

    static {
        setBaseTransfer(XFER_BASE);
    }

    /**
     * 1.12's {@code Duct.Energy.BaseTransfer} config value (default {@value #XFER_BASE} RF/t for a Leadstone
     * Fluxduct): every tier's transfer and capacity scale with it. Ducts read it when they are created.
     */
    public static void setBaseTransfer(int xfer) {

        xfer = Math.max(XFER_MIN, Math.min(XFER_MAX, xfer));
        for (int i = 0; i < BASE_CAPACITY.length; i++) {
            CAPACITY[i] = BASE_CAPACITY[i] * xfer;
            XFER[i] = BASE_XFER[i] * xfer;
        }
    }

    public GridEnergy(Level world, int transferLimit, int capacity) {

        super(world);

        this.transferLimit = transferLimit;
        this.capacity = capacity;
        myStorage = new EnergyStorageRF(GridEnergy.this.capacity, GridEnergy.this.transferLimit) {

            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {

                return trackIn(super.receiveEnergy(maxReceive, simulate), simulate);
            }

            @Override
            public int extractEnergy(int maxExtract, boolean simulate) {

                return trackOut(super.extractEnergy(maxExtract, simulate), simulate);
            }
        };
    }

    @Override
    public void addNode(DuctUnitEnergy aMultiBlock) {

        super.addNode(aMultiBlock);

        if (aMultiBlock.getEnergyForGrid() > 0) {
            myStorage.modifyEnergyStored(aMultiBlock.getEnergyForGrid());
        }
    }

    @Override
    public void balanceGrid() {

        myStorage.setCapacity(nodeSet.size() * capacity);
    }

    @Override
    public void destroyNode(IGridTile node) {

        if (node.isNode()) {
            ((DuctUnitEnergy) node).setEnergyForGrid(getNodeShare((DuctUnitEnergy) node));
        }
        super.destroyNode(node);
    }

    @Override
    public void removeBlock(DuctUnitEnergy oldBlock) {

        if (oldBlock.isNode()) {
            oldBlock.setEnergyForGrid(getNodeShare(oldBlock));
        }
        super.removeBlock(oldBlock);
    }

    @Override
    public void tickGrid() {

        super.tickGrid();

        if (!nodeSet.isEmpty() && myStorage.getEnergyStored() > 0) {
            currentEnergy = myStorage.getEnergyStored() / nodeSet.size();
            extraEnergy = myStorage.getEnergyStored() % nodeSet.size();
            for (IGridTile m : nodeSet) {
                if (!m.tickPass(0) || m.getGrid() == null) {
                    break;
                }
            }
        }
    }

    @Override
    public boolean canAddBlock(IGridTile aBlock) {

        return aBlock instanceof DuctUnitEnergy && ((DuctUnitEnergy) aBlock).getTransferLimit() == transferLimit;
    }

    @Override
    public boolean canGridsMerge(MultiBlockGrid grid) {

        return super.canGridsMerge(grid) && ((GridEnergy) grid).transferLimit == this.transferLimit;
    }

    @Override
    protected int getLevel() {

        return myStorage.getEnergyStored();
    }

    @Override
    protected String getUnit() {

        return "RF";
    }

    /* HELPERS */
    public void useEnergy(int energyUsed) {

        myStorage.extractEnergy(energyUsed, false);

        if (energyUsed > currentEnergy) {
            extraEnergy -= (energyUsed - currentEnergy);
            extraEnergy = Math.max(0, extraEnergy);
        }
    }

    public boolean isPowered() {

        return myStorage.getEnergyStored() > 0;
    }

    public int getNodeShare(DuctUnitEnergy ductEnergy) {

        return nodeSet.size() == 1 ? myStorage.getEnergyStored() : isFirstMultiblock(ductEnergy) ? myStorage.getEnergyStored() / nodeSet.size() + myStorage.getEnergyStored() % nodeSet.size() : myStorage.getEnergyStored() / nodeSet.size();
    }

    public int getSendableEnergy() {

        return Math.min(myStorage.getMaxExtract(), currentEnergy == 0 ? extraEnergy : currentEnergy);
    }

    public int receiveEnergy(int maxReceive, boolean simulate) {

        return myStorage.receiveEnergy(maxReceive, simulate);
    }

}
