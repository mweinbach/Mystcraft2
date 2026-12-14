package cofh.thermaldynamics.util;

import cofh.thermaldynamics.duct.item.DuctUnitItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;

import java.util.HashSet;
import java.util.Iterator;

/**
 * Advances travelling items and center-line pulses of item ducts on the client between server updates. 1.12 cleared
 * its sets on reaching the main menu; this clears them when the client leaves a world.
 */
public class TickHandlerClient {

    public static final HashSet<DuctUnitItem> tickBlocks = new HashSet<>();
    public static final HashSet<DuctUnitItem> tickBlocksToAdd = new HashSet<>();
    public static final HashSet<DuctUnitItem> tickBlocksToRemove = new HashSet<>();

    private TickHandlerClient() {

    }

    @Environment (EnvType.CLIENT)
    public static void register() {

        ClientTickEvents.END_CLIENT_TICK.register(TickHandlerClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(TickHandlerClient::clear));
    }

    @Environment (EnvType.CLIENT)
    private static void tick(Minecraft mc) {

        if (!tickBlocksToAdd.isEmpty()) {
            tickBlocks.addAll(tickBlocksToAdd);
            tickBlocksToAdd.clear();
        }
        if (!mc.isPaused() && !tickBlocks.isEmpty()) {
            for (Iterator<DuctUnitItem> iterator = tickBlocks.iterator(); iterator.hasNext(); ) {
                DuctUnitItem aCond = iterator.next();
                if (aCond.isOutdated()) {
                    iterator.remove();
                } else {
                    aCond.tickItemsClient();
                }
            }
            tickBlocks.removeAll(tickBlocksToRemove);
            tickBlocksToRemove.clear();
        }
    }

    public static void clear() {

        tickBlocks.clear();
        tickBlocksToAdd.clear();
        tickBlocksToRemove.clear();
    }

}
