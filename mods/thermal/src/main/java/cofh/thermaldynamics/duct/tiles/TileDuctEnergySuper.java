package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Attachment;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergySuper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cryo-Stabilized Fluxduct: no internal buffer, energy is passed straight to the receivers on the grid.
 */
public class TileDuctEnergySuper extends TileGridSingle {

    public TileDuctEnergySuper(Duct duct, BlockPos pos, BlockState state) {

        super(DuctToken.ENERGY, duct, pos, state);
    }

    @Override
    public DuctUnit createDuctUnit(DuctToken token, Duct ductType) {

        return new DuctUnitEnergySuper(this, ductType, 100, 100);
    }

    @Override
    public boolean addAttachment(Attachment attachment) {

        return false;
    }

}
