package cofh.thermaldynamics.duct.item;

import cofh.thermaldynamics.util.InventoryHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * The route found by the last simulated insertion into an itemduct or servo face.
 * <p>
 * Fabric Transfer API insertions into CoFH handlers are simulated inside the transaction and executed after the
 * outer transaction commits, when no transaction may be opened. Routing an item simulates insertion into the
 * destination inventories (Fabric storages), so the execution reuses the route its simulation found in the same
 * tick instead of routing again. 1.12 had no such split.
 */
public final class PendingRoute {

    private int side = -1;
    private long tick;
    @Nullable
    private TravelingItem route;

    public void remember(Level level, int side, TravelingItem route) {

        this.side = side;
        this.tick = level.getGameTime();
        this.route = route;
    }

    /** The remembered route for inserting {@code item} from {@code side} this tick, consumed; or null. */
    @Nullable
    public TravelingItem take(Level level, int side, ItemStack item) {

        TravelingItem pending = route;
        if (pending == null || this.side != side || tick != level.getGameTime() || !InventoryHelper.itemsIdentical(pending.stack, item) || item.getCount() > pending.stack.getCount()) {
            return null;
        }
        route = null;
        pending.stack.setCount(item.getCount());
        return pending;
    }

}
