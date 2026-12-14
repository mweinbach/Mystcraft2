package mekanism.common.integration.energy.teamreborn;

import mekanism.api.Action;
import mekanism.api.energy.IStrictEnergyHandler;
import mekanism.api.math.FloatingLong;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric: exposes a Mekanism energy handler as a Team Reborn Energy storage (upstream exposed it as Forge Energy). What a
 * transaction moves is checked by simulating against the handler and applied to it when the outermost transaction commits.
 */
public class TREnergyIntegration extends SnapshotParticipant<Long> implements EnergyStorage {

    private final IStrictEnergyHandler handler;
    //Energy (in E) inserted (positive) or extracted (negative) by the open transactions
    private long pending;

    public TREnergyIntegration(IStrictEnergyHandler handler) {
        this.handler = handler;
    }

    /**
     * Inserts up to {@code maxAmount} E into the handler.
     *
     * @return how many E were (or, when simulating, would be) inserted
     */
    public static long insert(IStrictEnergyHandler handler, long maxAmount, Action action) {
        if (maxAmount <= 0) {
            return 0;
        }
        FloatingLong toInsert = EnergyUnit.FORGE_ENERGY.convertFrom(maxAmount);
        if (action.execute()) {
            //Before we can actually execute it we need to simulate to calculate how much we can actually insert
            FloatingLong simulatedRemainder = handler.insertEnergy(toInsert, Action.SIMULATE);
            if (simulatedRemainder.equals(toInsert)) {
                //Nothing can be inserted at all, just exit quickly
                return 0;
            }
            //Convert how much we could insert back to E so that it gets appropriately clamped so that for example 1.5 E gets treated
            // as trying to insert 1 E for how much we actually will accept, and then convert that clamped value to go back to Joules
            // so that we don't allow inserting a tiny bit of extra for "free" and end up creating power from nowhere
            toInsert = convertToAndBack(toInsert.subtract(simulatedRemainder));
            if (toInsert.isZero()) {
                return 0;
            }
        }
        FloatingLong remainder = handler.insertEnergy(toInsert, action);
        if (remainder.equals(toInsert)) {
            return 0;
        }
        return EnergyUnit.FORGE_ENERGY.convertToAsLong(toInsert.subtract(remainder));
    }

    /**
     * Extracts up to {@code maxAmount} E from the handler.
     *
     * @return how many E were (or, when simulating, would be) extracted
     */
    public static long extract(IStrictEnergyHandler handler, long maxAmount, Action action) {
        if (maxAmount <= 0) {
            return 0;
        }
        FloatingLong toExtract = EnergyUnit.FORGE_ENERGY.convertFrom(maxAmount);
        if (action.execute()) {
            //Simulate first and clamp to whole E, so that we never remove a fraction of an E the caller does not receive
            toExtract = convertToAndBack(handler.extractEnergy(toExtract, Action.SIMULATE));
            if (toExtract.isZero()) {
                return 0;
            }
        }
        return EnergyUnit.FORGE_ENERGY.convertToAsLong(handler.extractEnergy(toExtract, action));
    }

    private static FloatingLong convertToAndBack(FloatingLong value) {
        return EnergyUnit.FORGE_ENERGY.convertFrom(EnergyUnit.FORGE_ENERGY.convertToAsLong(value));
    }

    private static long saturatedAdd(long a, long b) {
        long sum = a + b;
        return ((a ^ sum) & (b ^ sum)) < 0 ? Long.MAX_VALUE : sum;
    }

    @Override
    public boolean supportsInsertion() {
        //Mark that we can receive energy if we can insert energy
        if (handler.insertEnergy(FloatingLong.ONE, Action.SIMULATE).smallerThan(FloatingLong.ONE)) {
            return true;
        }
        //Or all our containers are full. This isn't fully accurate but will give the best
        // accuracy to other mods of if we may be able to receive given we are predicate based
        // instead of having strict can receive checks
        for (int container = 0, containers = handler.getEnergyContainerCount(); container < containers; container++) {
            if (!handler.getNeededEnergy(container).isZero()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        if (pending < 0 || maxAmount <= 0) {
            return 0;
        }
        long accepted = Math.min(maxAmount, insert(handler, saturatedAdd(pending, maxAmount), Action.SIMULATE) - pending);
        if (accepted <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        pending += accepted;
        return accepted;
    }

    @Override
    public boolean supportsExtraction() {
        //Mark that we can provide energy if we can extract energy
        if (!handler.extractEnergy(FloatingLong.ONE, Action.SIMULATE).isZero()) {
            return true;
        }
        //Or all our containers are empty. This isn't fully accurate but will give the best
        // accuracy to other mods of if we may be able to extract given we are predicate based
        // instead of having strict can receive checks
        for (int container = 0, containers = handler.getEnergyContainerCount(); container < containers; container++) {
            if (!handler.getEnergy(container).isZero()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        if (pending > 0 || maxAmount <= 0) {
            return 0;
        }
        long already = -pending;
        long accepted = Math.min(maxAmount, extract(handler, saturatedAdd(already, maxAmount), Action.SIMULATE) - already);
        if (accepted <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        pending -= accepted;
        return accepted;
    }

    @Override
    public long getAmount() {
        long energy = 0;
        for (int container = 0, containers = handler.getEnergyContainerCount(); container < containers; container++) {
            energy = saturatedAdd(energy, EnergyUnit.FORGE_ENERGY.convertToAsLong(handler.getEnergy(container)));
        }
        return Math.max(0, saturatedAdd(energy, pending));
    }

    @Override
    public long getCapacity() {
        long maxEnergy = 0;
        for (int container = 0, containers = handler.getEnergyContainerCount(); container < containers; container++) {
            maxEnergy = saturatedAdd(maxEnergy, EnergyUnit.FORGE_ENERGY.convertToAsLong(handler.getMaxEnergy(container)));
        }
        return maxEnergy;
    }

    @Override
    protected Long createSnapshot() {
        return pending;
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        pending = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        long committed = pending;
        pending = 0;
        if (committed > 0) {
            insert(handler, committed, Action.EXECUTE);
        } else if (committed < 0) {
            extract(handler, -committed, Action.EXECUTE);
        }
    }
}
