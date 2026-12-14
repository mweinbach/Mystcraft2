package mekanism.common.integration.energy.teamreborn;

import mekanism.api.Action;
import mekanism.api.annotations.NothingNullByDefault;
import mekanism.api.energy.IStrictEnergyHandler;
import mekanism.api.math.FloatingLong;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric: a Team Reborn Energy storage as a Mekanism energy handler (upstream wrapped Forge Energy). Each call runs in its own
 * transaction, nested in the current one when there is one; simulating aborts it.
 */
//Note: When wrapping joules to a whole number based energy type we don't need to add any extra simulation steps
// for insert or extract when executing as we will always round down the number and just act upon a lower max requested amount
@NothingNullByDefault
public class TRStrictEnergyHandler implements IStrictEnergyHandler {

    private final EnergyStorage storage;

    public TRStrictEnergyHandler(EnergyStorage storage) {
        this.storage = storage;
    }

    @Override
    public int getEnergyContainerCount() {
        return 1;
    }

    @Override
    public FloatingLong getEnergy(int container) {
        return container == 0 ? EnergyUnit.FORGE_ENERGY.convertFrom(storage.getAmount()) : FloatingLong.ZERO;
    }

    @Override
    public void setEnergy(int container, FloatingLong energy) {
        //Not implemented or directly needed
    }

    @Override
    public FloatingLong getMaxEnergy(int container) {
        return container == 0 ? EnergyUnit.FORGE_ENERGY.convertFrom(storage.getCapacity()) : FloatingLong.ZERO;
    }

    @Override
    public FloatingLong getNeededEnergy(int container) {
        return container == 0 ? EnergyUnit.FORGE_ENERGY.convertFrom(Math.max(0, storage.getCapacity() - storage.getAmount())) : FloatingLong.ZERO;
    }

    @Override
    public FloatingLong insertEnergy(int container, FloatingLong amount, @NotNull Action action) {
        if (container == 0 && storage.supportsInsertion()) {
            long toInsert = EnergyUnit.FORGE_ENERGY.convertToAsLong(amount);
            if (toInsert > 0) {
                long inserted;
                try (Transaction transaction = open()) {
                    inserted = storage.insert(toInsert, transaction);
                    if (action.execute()) {
                        transaction.commit();
                    }
                }
                if (inserted > 0) {
                    //Only bother converting back if any was inserted
                    return amount.subtract(EnergyUnit.FORGE_ENERGY.convertFrom(inserted));
                }
            }
        }
        return amount;
    }

    @Override
    public FloatingLong extractEnergy(int container, FloatingLong amount, @NotNull Action action) {
        if (container == 0 && storage.supportsExtraction()) {
            long toExtract = EnergyUnit.FORGE_ENERGY.convertToAsLong(amount);
            if (toExtract > 0) {
                long extracted;
                try (Transaction transaction = open()) {
                    extracted = storage.extract(toExtract, transaction);
                    if (action.execute()) {
                        transaction.commit();
                    }
                }
                return EnergyUnit.FORGE_ENERGY.convertFrom(extracted);
            }
        }
        return FloatingLong.ZERO;
    }

    private static Transaction open() {
        TransactionContext current = Transaction.getCurrentUnsafe();
        return current == null ? Transaction.openOuter() : current.openNested();
    }
}
