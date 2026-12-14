package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Itemducts. 1.12's {@code Basic/Fast/Energy/EnergyFast} x {@code Transparent/Opaque} subclasses are the static
 * factories below; speed comes from the duct type's {@code type} (see {@code DuctUnitItem._DUCT_LEN}), the windowed
 * or opaque look from the duct type. The Warp (ender) itemduct, commented out in 1.12, is {@link TileDuctItemWarp}.
 */
public class TileDuctItem extends TileGridStructureBase {

    public TileDuctItem(Duct duct, BlockPos pos, BlockState state) {

        super(duct, pos, state);
        addDuctUnits(DuctToken.ITEMS, new DuctUnitItem(this, duct));
    }

    @Override
    protected DuctToken getPrimaryDuctToken() {

        return DuctToken.ITEMS;
    }

    /** Itemduct and Impulse Itemduct. */
    public static TileDuctItem basic(Duct duct, BlockPos pos, BlockState state) {

        return new TileDuctItem(duct, pos, state);
    }

    /** Signalum-Plated (Impulse) Itemduct: also carries energy at the Hardened Fluxduct rate. */
    public static TileDuctItem energy(Duct duct, BlockPos pos, BlockState state) {

        TileDuctItem tile = new TileDuctItem(duct, pos, state);
        tile.addDuctUnits(DuctToken.ENERGY, new DuctUnitEnergy(tile, duct, GridEnergy.XFER[1], GridEnergy.XFER[1] * 5));
        return tile;
    }

}
