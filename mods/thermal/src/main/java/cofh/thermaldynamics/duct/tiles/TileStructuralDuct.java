package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import cofh.thermaldynamics.duct.DuctUnitStructural;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;

import javax.annotation.Nullable;
import java.util.Collections;

public class TileStructuralDuct extends TileGrid {

    final Duct ductType;
    final DuctUnitStructural structural;

    /**
     * 1.12 used this block entity for the structural duct, the empty Fluxduct crafting stages and the untreated
     * Viaduct frame, and it always reported the structural duct type: a placed empty Fluxduct looked, connected and
     * selected like a Structuralduct while still dropping itself (1.12 dropped by block metadata, the port by block).
     * The port does the same for the empty Fluxducts; the Viaduct frame keeps its own large frame.
     */
    public TileStructuralDuct(Duct ductType, BlockPos pos, BlockState state) {

        super(ductType, pos, state);
        this.ductType = ductType.ductType == Duct.Type.CRAFTING && TDDucts.structure != null ? TDDucts.structure : ductType;
        this.structural = new DuctUnitStructural(this, this.ductType);
    }

    @Nullable
    @Override
    public <T extends DuctUnit<T, G, C>, G extends MultiBlockGrid<T>, C> T getDuct(DuctToken<T, G, C> token) {

        if (token == DuctToken.STRUCTURAL) {
            return (T) structural;
        }
        return null;
    }

    @Override
    public Iterable<DuctUnit> getDuctUnits() {

        return Collections.singleton(structural);
    }

    @Override
    public Duct getDuctType() {

        return ductType;
    }

}
