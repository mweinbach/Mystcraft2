package cofh.thermalexpansion.block.plate;

import cofh.lib.energy.EnergyStorageCoFH;
import cofh.lib.transfer.IEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Thermal Expansion 1.7.10's {@code TilePlatePoweredBase}: a plate with an energy buffer that only connects on the
 * face it is mounted on (energy comes from the block behind it), and a round, direction-less top (direction 7).
 * Its trigger box fills the whole block, as in 1.7.10.
 */
public class TilePlatePoweredBase extends TilePlateBase {

    public TilePlatePoweredBase(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int maxReceive) {

        super(type, pos, state);
        direction = 7;
        energyStorage = new EnergyStorageCoFH(capacity, maxReceive, 0);
        updateAugmentState();
        updateHandlers();
    }

    @Override
    public boolean canRotate() {

        return false;
    }

    @Override
    protected boolean keepEnergy() {

        return true;
    }

    @Override
    protected IEnergyStorage getEnergyCapability(@Nullable Direction side) {

        if (side != null && side.get3DDataValue() != getAlignment()) {
            return null;
        }
        return super.getEnergyCapability(side);
    }

}
