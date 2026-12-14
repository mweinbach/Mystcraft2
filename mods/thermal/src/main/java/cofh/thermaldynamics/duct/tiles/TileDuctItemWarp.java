package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergyWarp;
import cofh.thermaldynamics.duct.item.DuctUnitItemWarp;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Warp Itemduct (1.12's commented-out {@code TileDuctItem.Warp}, 1.7.10's {@code TileItemDuctEnder}): an itemduct
 * with an internal energy store that powers instant item transport.
 */
public class TileDuctItemWarp extends TileDuctItem {

    public TileDuctItemWarp(Duct duct, BlockPos pos, BlockState state) {

        super(duct, pos, state);
        DuctUnitEnergyWarp energy = new DuctUnitEnergyWarp(this, duct);
        addDuctUnits(DuctToken.ENERGY, energy);
        addDuctUnits(DuctToken.ITEMS, new DuctUnitItemWarp(this, duct, energy));
    }

}
