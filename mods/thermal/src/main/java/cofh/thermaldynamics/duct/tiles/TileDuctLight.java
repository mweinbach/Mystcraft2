package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.light.DuctUnitLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Luxduct (1.12's {@code TileDuctLight}). 1.12 made it a single-unit tile ({@code TileGridSingle}) with no structural
 * part; the port gives it the structural part every other duct has, so Redstone Relays can be attached and their
 * signal lights the ducts, as relays (signallers) could in Thermal Dynamics 1.7.10.
 */
public class TileDuctLight extends TileGridStructureBase {

    public TileDuctLight(Duct duct, BlockPos pos, BlockState state) {

        super(duct, pos, state);
        addDuctUnits(DuctToken.LIGHT, new DuctUnitLight(this, duct));
    }

    @Override
    protected DuctToken getPrimaryDuctToken() {

        return DuctToken.LIGHT;
    }

}
