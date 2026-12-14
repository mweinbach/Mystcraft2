package cofh.thermaldynamics.duct.energy;

import cofh.thermaldynamics.duct.item.DuctUnitItemWarp;
import cofh.thermaldynamics.duct.tiles.DuctToken;
import cofh.thermaldynamics.init.TDProps;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import com.google.common.collect.Iterables;
import net.minecraft.world.level.Level;

/**
 * The internal energy grid of Warp Itemducts (1.7.10's {@code EnergySubGridEnder}). It is powered while it holds
 * enough energy for one warp ({@link TDProps#ENDER_TRANSMIT_COST}); whenever that changes, or ducts join, every duct's
 * item part is told so clients switch between the travelling-item and the powered (starfield) look.
 */
public class GridEnergyWarp extends GridEnergy {

    private boolean updateRenderer = true;
    private boolean wasPowered = false;

    public GridEnergyWarp(Level world, int transferLimit, int capacity) {

        super(world, transferLimit, capacity);
    }

    @Override
    public boolean isPowered() {

        return myStorage.getEnergyStored() >= TDProps.ENDER_TRANSMIT_COST;
    }

    @Override
    public void tickGrid() {

        super.tickGrid();

        boolean powered = isPowered();
        if (updateRenderer || powered != wasPowered) {
            updateRenderer = false;
            wasPowered = powered;
            for (DuctUnitEnergy energy : Iterables.concat(nodeSet, idleSet)) {
                DuctUnitItemWarp item = energy.parent.getDuct(DuctToken.ITEMS) instanceof DuctUnitItemWarp warp ? warp : null;
                if (item != null) {
                    item.updateRender();
                }
            }
        }
    }

    @Override
    public void addBlock(DuctUnitEnergy aBlock) {

        super.addBlock(aBlock);
        updateRenderer = true;
    }

    @Override
    public void mergeGrids(MultiBlockGrid<DuctUnitEnergy> theGrid) {

        super.mergeGrids(theGrid);
        updateRenderer = true;
    }

}
