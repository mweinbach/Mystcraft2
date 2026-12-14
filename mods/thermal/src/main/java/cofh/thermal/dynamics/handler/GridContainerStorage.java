package cofh.thermal.dynamics.handler;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Holds one {@link GridContainer} per level. Upstream attaches it as a Forge level capability, which Forge saves with
 * the level; here server levels keep it in {@link SavedData} ({@code data/thermal_dynamics_grids.dat}) and client
 * levels in memory.
 */
public final class GridContainerStorage {

    private static final String DATA_NAME = "thermal_dynamics_grids";
    private static final Map<Level, GridContainer> CLIENT = new WeakHashMap<>();

    private GridContainerStorage() {

    }

    @Nullable
    public static GridContainer get(Level level) {

        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getDataStorage().computeIfAbsent(tag -> Data.load(serverLevel, tag), () -> new Data(serverLevel), DATA_NAME).container;
        }
        synchronized (CLIENT) {
            return CLIENT.computeIfAbsent(level, GridContainer::new);
        }
    }

    private static class Data extends SavedData {

        private final GridContainer container;

        Data(ServerLevel level) {

            this.container = new GridContainer(level);
        }

        static Data load(ServerLevel level, CompoundTag tag) {

            Data data = new Data(level);
            data.container.deserializeNBT(tag.getList("grids", Tag.TAG_COMPOUND));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {

            ListTag grids = container.serializeNBT();
            tag.put("grids", grids);
            return tag;
        }

        @Override
        public boolean isDirty() {

            // Grids change every tick; like Forge's level capability data, always save.
            return true;
        }

    }

}
