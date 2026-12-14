package cofh.thermal.cultivation.event;

import cofh.thermal.cultivation.item.WateringCanItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class TCulCommonEvents {

    private TCulCommonEvents() {

    }

    // Port: Forge LevelTickEvent (server, END) -> Fabric END_WORLD_TICK.
    public static void register() {

        ServerTickEvents.END_WORLD_TICK.register(WateringCanItem::growPlants);
    }

}
