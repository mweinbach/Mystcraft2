package cofh.thermaldynamics.duct.energy;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.tiles.TileGrid;

/**
 * The energy part of a Warp Itemduct (1.12's commented-out {@code TileDuctItem.Warp}: a 400 RF/t, 1,000 RF per node
 * {@link DuctUnitEnergyStorage}). It takes energy from any neighbouring energy source (including Fluxducts) and only
 * joins other Warp Itemducts; it never passes energy on. Its grid tracks whether the ducts are powered.
 */
public class DuctUnitEnergyWarp extends DuctUnitEnergyStorage {

    public static final int TRANSFER = 400;
    public static final int CAPACITY = 1000;

    public DuctUnitEnergyWarp(TileGrid parent, Duct duct) {

        super(parent, duct, TRANSFER, CAPACITY);
    }

    @Override
    public GridEnergy createGrid() {

        return new GridEnergyWarp(world(), getTransferLimit(), getCapacity());
    }

}
