package cofh.lib.transfer;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Makes CoFH's non-transactional handlers safe behind the Fabric Transfer API.
 * <p>
 * CoFH handlers only know "simulate" and "execute", so an adapter cannot undo a change once made. Instead, an adapter
 * simulates each request on top of the changes already promised in the open transaction, records what it promised
 * here, and the journal executes the recorded changes only when the outermost transaction commits. An aborted
 * transaction (nested or outer) drops the changes it recorded.
 * <p>
 * Promises within one transaction stack per {@code group} (a handler, or one slot of it) and {@code key} (direction
 * and resource). A request that would mix keys in one group, such as filling a tank with a fluid while a drain of it
 * is pending, is refused rather than guessed at, so a transaction can never promise more than the handler can do.
 */
final class HandlerJournal {

    private static final Map<Object, HandlerJournal> OPEN = new IdentityHashMap<>();

    private record Change(Object group, Object key, long amount, Runnable apply) {

    }

    private final List<Change> changes = new ArrayList<>();
    private final List<TransactionContext> tracked = new ArrayList<>();

    private HandlerJournal() {

    }

    /** The journal of {@code handler} for the transaction tree {@code tx} belongs to. */
    static HandlerJournal of(Object handler, TransactionContext tx) {

        HandlerJournal journal = OPEN.get(handler);
        if (journal == null) {
            HandlerJournal created = new HandlerJournal();
            OPEN.put(handler, created);
            tx.getOpenTransaction(0).addOuterCloseCallback(result -> {
                OPEN.remove(handler);
                if (result.wasCommitted()) {
                    created.apply();
                }
            });
            journal = created;
        }
        journal.track(tx);
        return journal;
    }

    /** Registers each open transaction once, so its abort can drop what was recorded since it first saw us. */
    private void track(TransactionContext tx) {

        for (int depth = 0; depth <= tx.nestingDepth(); ++depth) {
            TransactionContext level = tx.getOpenTransaction(depth);
            if (depth < tracked.size() && tracked.get(depth) == level) {
                continue;
            }
            untrackFrom(depth);
            tracked.add(level);
            int mark = changes.size();
            int levelDepth = depth;
            level.addCloseCallback((closing, result) -> {
                if (result.wasAborted() && changes.size() > mark) {
                    changes.subList(mark, changes.size()).clear();
                }
                if (levelDepth < tracked.size() && tracked.get(levelDepth) == closing) {
                    untrackFrom(levelDepth);
                }
            });
        }
    }

    private void untrackFrom(int depth) {

        while (tracked.size() > depth) {
            tracked.remove(tracked.size() - 1);
        }
    }

    /**
     * The amount already promised for {@code key} in {@code group}, or -1 if the group has a promise under another
     * key and the request must be refused.
     */
    long pending(Object group, Object key) {

        long total = 0;
        for (Change change : changes) {
            if (change.group.equals(group)) {
                if (!change.key.equals(key)) {
                    return -1;
                }
                total += change.amount;
            }
        }
        return total;
    }

    void record(Object group, Object key, long amount, Runnable apply) {

        if (amount > 0) {
            changes.add(new Change(Objects.requireNonNull(group), Objects.requireNonNull(key), amount, apply));
        }
    }

    private void apply() {

        for (Change change : changes) {
            change.apply.run();
        }
        changes.clear();
    }

}
