package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Leadstone, Hardened, Redstone Energy, Signalum and Resonant Fluxducts. 1.12 had one subclass per tier; the tier now
 * comes from the duct type the block passes in.
 */
public class TileDuctEnergy extends TileGridStructureBase {

    public TileDuctEnergy(Duct duct, BlockPos pos, BlockState state) {

        super(duct, pos, state);
        addDuctUnits(DuctToken.ENERGY, new DuctUnitEnergy(this, duct));
    }

    @Override
    protected DuctToken getPrimaryDuctToken() {

        return DuctToken.ENERGY;
    }

}
