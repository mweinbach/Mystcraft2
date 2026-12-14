package cofh.lib.transfer;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/**
 * Records CoFH storage changes in the Fabric transaction that is open, if any, so an aborted transaction restores
 * them. CoFH's base storages call {@link #record(SnapshotParticipant)} before every real change.
 */
public final class Journal {

    private Journal() {

    }

    public static void record(SnapshotParticipant<?> participant) {

        if (Transaction.isOpen() && Transaction.getLifecycle() == Transaction.Lifecycle.OPEN) {
            TransactionContext tx = Transaction.getCurrentUnsafe();
            if (tx != null) {
                participant.updateSnapshots(tx);
            }
        }
    }

}
