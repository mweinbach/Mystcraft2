package cofh.thermal.dynamics.handler;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;

public class GridEvents {

    public static void register() {

        // Load saved grids before chunks report in.
        ServerWorldEvents.LOAD.register((server, level) -> GridContainerStorage.get(level));
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            GridContainer gridContainer = GridContainerStorage.get(level);
            if (gridContainer != null) {
                gridContainer.onWorldTick();
            }
        });
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            GridContainer gridContainer = GridContainerStorage.get(level);
            if (gridContainer != null) {
                gridContainer.onChunkLoad(chunk);
            }
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            GridContainer gridContainer = GridContainerStorage.get(level);
            if (gridContainer != null) {
                gridContainer.onChunkUnload(chunk);
            }
        });
    }

}
