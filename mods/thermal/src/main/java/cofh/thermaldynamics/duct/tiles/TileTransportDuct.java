package cofh.thermaldynamics.duct.tiles;

import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import cofh.thermaldynamics.duct.entity.DuctUnitTransportLinking;
import cofh.thermaldynamics.duct.entity.DuctUnitTransportLongRange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Viaducts: a single transport duct unit and no structural unit, as in 1.12. The Long Range and Linking Viaducts are
 * the nested factories.
 */
public class TileTransportDuct extends TileGridSingle {

    public TileTransportDuct(Duct duct, BlockPos pos, BlockState state) {

        super(DuctToken.TRANSPORT, duct, pos, state);
    }

    @Override
    protected DuctUnit createDuctUnit(DuctToken token, Duct ductType) {

        return new DuctUnitTransport(this, ductType);
    }

    public static class LongRange extends TileTransportDuct {

        public LongRange(Duct duct, BlockPos pos, BlockState state) {

            super(duct, pos, state);
        }

        @Override
        protected DuctUnit createDuctUnit(DuctToken token, Duct ductType) {

            return new DuctUnitTransportLongRange(this, ductType);
        }

    }

    public static class Linking extends TileTransportDuct {

        public Linking(Duct duct, BlockPos pos, BlockState state) {

            super(duct, pos, state);
        }

        @Override
        protected DuctUnit createDuctUnit(DuctToken token, Duct ductType) {

            return new DuctUnitTransportLinking(this, ductType);
        }

    }

}
