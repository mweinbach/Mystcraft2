package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.energy.DuctUnitEnergy;
import cofh.thermaldynamics.duct.energy.GridEnergy;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluid;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluidSuper;
import cofh.thermaldynamics.duct.fluid.DuctUnitFluidTemperate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fluiducts. 1.12's {@code Basic/Hardened/Energy/Super} x {@code Transparent/Opaque} subclasses are the static
 * factories below; the windowed or opaque look comes from the duct type.
 */
public class TileDuctFluid extends TileGridStructureBase {

    public TileDuctFluid(Duct duct, BlockPos pos, BlockState state) {

        super(duct, pos, state);
        addDuctUnits(DuctToken.FLUID, new DuctUnitFluid(this, duct));
    }

    @Override
    protected DuctToken getPrimaryDuctToken() {

        return DuctToken.FLUID;
    }

    /** Fluiduct: bursts when its contents are very hot or cold. */
    public static TileDuctFluid basic(Duct duct, BlockPos pos, BlockState state) {

        TileDuctFluid tile = new TileDuctFluid(duct, pos, state, null, false);
        tile.addDuctUnits(DuctToken.FLUID, new DuctUnitFluidTemperate(tile, duct));
        return tile;
    }

    public static TileDuctFluid hardened(Duct duct, BlockPos pos, BlockState state) {

        return new TileDuctFluid(duct, pos, state);
    }

    /** Signalum-Plated Fluiduct: also carries energy at the Hardened Fluxduct rate. */
    public static TileDuctFluid energy(Duct duct, BlockPos pos, BlockState state) {

        TileDuctFluid tile = new TileDuctFluid(duct, pos, state);
        tile.addDuctUnits(DuctToken.ENERGY, new DuctUnitEnergy(tile, duct, GridEnergy.XFER[1], GridEnergy.XFER[1] * 5));
        return tile;
    }

    public static TileDuctFluid superLaminar(Duct duct, BlockPos pos, BlockState state) {

        TileDuctFluid tile = new TileDuctFluid(duct, pos, state, null, false);
        tile.addDuctUnits(DuctToken.FLUID, new DuctUnitFluidSuper(tile, duct));
        return tile;
    }

    private TileDuctFluid(Duct duct, BlockPos pos, BlockState state, Void unused, boolean addDefault) {

        super(duct, pos, state);
    }

}
