package cofh.thermaldynamics.duct.entity;

import cofh.thermaldynamics.multiblock.IGridTile;
import cofh.thermaldynamics.multiblock.MultiBlockGridWithRoutes;
import net.minecraft.world.level.Level;

/**
 * The grid of connected Viaducts, with route caches between their end points.
 */
public class GridTransport extends MultiBlockGridWithRoutes<DuctUnitTransportBase, GridTransport> {

    public GridTransport(Level world) {

        super(world);
    }

    @Override
    public boolean canAddBlock(IGridTile aBlock) {

        return aBlock instanceof DuctUnitTransportBase;
    }

}
