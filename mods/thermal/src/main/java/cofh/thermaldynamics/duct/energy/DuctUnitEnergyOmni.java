package cofh.thermaldynamics.duct.energy;

import cofh.thermaldynamics.block.BlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.tiles.DuctUnit;
import cofh.thermaldynamics.duct.tiles.TileGrid;

import javax.annotation.Nonnull;

/**
 * The energy part of an Omniduct (the anonymous {@code DuctUnitEnergy} of 1.10.2 - 1.12's {@code TileDuctOmni}):
 * 1,000 RF/t and 1,000 RF per node. It joins only other Omniducts; Fluxducts and machines next to it are handled as
 * neighbouring energy blocks. Connections between Omniducts are drawn as clean duct joins.
 */
public class DuctUnitEnergyOmni extends DuctUnitEnergy {

    public static final int TRANSFER = 1000;
    public static final int CAPACITY = 1000;

    public DuctUnitEnergyOmni(TileGrid parent, Duct duct) {

        super(parent, duct, TRANSFER, CAPACITY);
    }

    public static boolean isOmni(Duct duct) {

        return duct != null && (duct == TDDucts.itemOmni || duct == TDDucts.itemOmniOpaque);
    }

    @Override
    public boolean canConnectToOtherDuct(DuctUnit<DuctUnitEnergy, GridEnergy, Cache> adjDuct, byte side, byte oppositeSide) {

        return super.canConnectToOtherDuct(adjDuct, side, oppositeSide) && isOmni(adjDuct.getDuctType());
    }

    @Nonnull
    @Override
    protected BlockDuct.ConnectionType getConnectionTypeDuct(DuctUnitEnergy duct, int side) {

        return BlockDuct.ConnectionType.CLEAN_DUCT;
    }

}
