package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergyOmni;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluidOmni;
import cofh.thermaldynamics.duct.item.DuctUnitItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Omniduct (1.10.2 - 1.12's {@code TileDuctOmni}, never registered upstream): one duct that carries items (as an
 * Itemduct), fluids (as a Hardened Fluiduct) and energy (1,000 RF/t, between Omniducts only).
 */
public class TileDuctOmni extends TileGridStructureBase {

    public TileDuctOmni(Duct duct, BlockPos pos, BlockState state) {

        super(duct, pos, state);
        addDuctUnits(DuctToken.ENERGY, new DuctUnitEnergyOmni(this, duct));
        addDuctUnits(DuctToken.ITEMS, new DuctUnitItem(this, duct));
        addDuctUnits(DuctToken.FLUID, new DuctUnitFluidOmni(this, duct));
    }

    @Override
    protected DuctToken getPrimaryDuctToken() {

        return DuctToken.ITEMS;
    }

}
