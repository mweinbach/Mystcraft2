package cofh.thermalexpansion.block.plate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Thermal Expansion 1.7.10's teleport frequencies ({@code TeleportChannelRegistry} with CoFH Core's
 * {@code RegistryEnderAttuned}): each channel ("_public_" or a player's own) holds numbered, named frequencies, each
 * held by one Teleport Plate whose position is its destination. Saved with the world (1.7.10:
 * {@code cofh/TeleportFrequencies.cfg}); Tesseracts do not share it (1.7.10 plates only linked to plates).
 */
public class TeleportRegistry extends SavedData {

    public static final String PUBLIC = "_public_";
    private static final String NAME = "thermalexpansion_teleport_plates";

    public record Entry(String name, ResourceKey<Level> dimension, BlockPos pos) {

    }

    private final Map<String, TreeMap<Integer, Entry>> channels = new HashMap<>();

    public static TeleportRegistry get(MinecraftServer server) {

        return server.overworld().getDataStorage().computeIfAbsent(TeleportRegistry::load, TeleportRegistry::new, NAME);
    }

    public int freeFrequency(String channel) {

        TreeMap<Integer, Entry> map = channels.get(channel);
        int freq = 1;
        while (map != null && map.containsKey(freq)) {
            ++freq;
        }
        return freq;
    }

    @Nullable
    public Entry get(String channel, int frequency) {

        TreeMap<Integer, Entry> map = channels.get(channel);
        return map == null ? null : map.get(frequency);
    }

    /** Claims a frequency for the plate at {@code pos}; false if another plate holds it. */
    public boolean add(String channel, int frequency, String name, ResourceKey<Level> dimension, BlockPos pos) {

        Entry cur = get(channel, frequency);
        if (cur != null && !(cur.dimension.equals(dimension) && cur.pos.equals(pos))) {
            return false;
        }
        channels.computeIfAbsent(channel, c -> new TreeMap<>()).put(frequency, new Entry(name, dimension, pos.immutable()));
        setDirty();
        return true;
    }

    public void remove(String channel, int frequency, ResourceKey<Level> dimension, BlockPos pos) {

        Entry cur = get(channel, frequency);
        if (cur != null && cur.dimension.equals(dimension) && cur.pos.equals(pos)) {
            channels.get(channel).remove(frequency);
            setDirty();
        }
    }

    public List<Map.Entry<Integer, Entry>> list(String channel) {

        TreeMap<Integer, Entry> map = channels.get(channel);
        return map == null ? List.of() : new ArrayList<>(map.entrySet());
    }

    public static TeleportRegistry load(CompoundTag nbt) {

        TeleportRegistry registry = new TeleportRegistry();
        ListTag list = nbt.getList("Frequencies", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag tag = list.getCompound(i);
            ResourceKey<Level> dim = ResourceKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(tag.getString("Dim")));
            registry.channels.computeIfAbsent(tag.getString("Channel"), c -> new TreeMap<>())
                    .put(tag.getInt("Freq"), new Entry(tag.getString("Name"), dim, BlockPos.of(tag.getLong("Pos"))));
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {

        ListTag list = new ListTag();
        channels.forEach((channel, map) -> map.forEach((freq, entry) -> {
            CompoundTag tag = new CompoundTag();
            tag.putString("Channel", channel);
            tag.putInt("Freq", freq);
            tag.putString("Name", entry.name);
            tag.putString("Dim", entry.dimension.location().toString());
            tag.putLong("Pos", entry.pos.asLong());
            list.add(tag);
        }));
        nbt.put("Frequencies", list);
        return nbt;
    }

}
