package cofh.thermalexpansion.block.ender;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The named frequencies of every Tesseract channel (CoFH Core 1.7.10's {@code ServerEnderChannelRegistry}, which kept
 * them in {@code <save>/cofh/EnderFrequencies.cfg}), saved with the world as {@code data/thermalexpansion_tesseract.dat}
 * in the overworld's data storage, so names are shared by every dimension.
 */
public class TesseractFrequencies extends SavedData {

    public static final String ID = "thermalexpansion_tesseract";
    public static final int MAX_FREQUENCY = 999;
    public static final int MAX_NAME_LENGTH = 30;

    private final Map<String, SortedMap<Integer, String>> channels = new HashMap<>();

    public TesseractFrequencies() {

    }

    public static TesseractFrequencies get(MinecraftServer server) {

        return server.overworld().getDataStorage().computeIfAbsent(TesseractFrequencies::load, TesseractFrequencies::new, ID);
    }

    public static TesseractFrequencies load(CompoundTag nbt) {

        TesseractFrequencies data = new TesseractFrequencies();
        CompoundTag channels = nbt.getCompound("Channels");
        for (String channel : channels.getAllKeys()) {
            ListTag list = channels.getList(channel, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); ++i) {
                CompoundTag entry = list.getCompound(i);
                data.put(channel, entry.getInt("Frequency"), entry.getString("Name"));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {

        CompoundTag channelsTag = new CompoundTag();
        channels.forEach((channel, map) -> {
            ListTag list = new ListTag();
            map.forEach((freq, name) -> {
                CompoundTag entry = new CompoundTag();
                entry.putInt("Frequency", freq);
                entry.putString("Name", name);
                list.add(entry);
            });
            channelsTag.put(channel, list);
        });
        nbt.put("Channels", channelsTag);
        return nbt;
    }

    private boolean put(String channel, int frequency, String name) {

        if (frequency < 0 || frequency > MAX_FREQUENCY || name == null || name.isBlank()) {
            return false;
        }
        name = name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
        String old = channels.computeIfAbsent(channel, c -> new TreeMap<>()).put(frequency, name);
        return !name.equals(old);
    }

    /** Names {@code frequency} on {@code channel}; true if anything changed. */
    public boolean setName(String channel, int frequency, String name) {

        boolean changed = put(channel, frequency, name);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    /** Removes the name of {@code frequency} on {@code channel}; true if it had one. */
    public boolean removeName(String channel, int frequency) {

        SortedMap<Integer, String> map = channels.get(channel);
        if (map == null || map.remove(frequency) == null) {
            return false;
        }
        if (map.isEmpty()) {
            channels.remove(channel);
        }
        setDirty();
        return true;
    }

    public SortedMap<Integer, String> names(String channel) {

        SortedMap<Integer, String> map = channels.get(channel);
        return map == null ? Collections.emptySortedMap() : Collections.unmodifiableSortedMap(map);
    }

}
