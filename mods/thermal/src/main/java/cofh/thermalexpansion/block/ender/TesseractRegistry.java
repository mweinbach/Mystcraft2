package cofh.thermalexpansion.block.ender;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CoFH Core 1.7.10's {@code EnderRegistry} as used by the Tesseract: the loaded Tesseracts of every channel and
 * frequency, across all dimensions of the server. A Tesseract registers when it joins a loaded level (or is tuned) and
 * leaves when it is broken, retuned or its chunk unloads, so only loaded Tesseracts are linked (as in 1.7.10).
 * <p>
 * 1.7.10 kept separate input and output lists per resource, filled when a Tesseract registered; the port keeps one list
 * per frequency and asks each Tesseract's current modes when sending, so a mode change needs no re-registration.
 * <p>
 * It also guards against recursion: while a Tesseract sends a resource, no Tesseract may start sending the same
 * resource (1.7.10 only stopped a Tesseract receiving its own sends, which let a loop through other blocks recurse).
 */
public final class TesseractRegistry {

    /** 1.7.10's channel of public Tesseracts; private, friends and team Tesseracts use their owner's channel. */
    public static final String PUBLIC = "_public_";

    private static final Map<String, Int2ObjectMap<List<TileTesseract>>> LINKS = new HashMap<>();
    private static final int[] SENDING = new int[Resource.VALUES.length];

    private TesseractRegistry() {

    }

    public enum Resource {
        ITEMS, FLUID, ENERGY;

        public static final Resource[] VALUES = values();
    }

    static void add(TileTesseract tile, String channel, int frequency) {

        List<TileTesseract> list = LINKS.computeIfAbsent(channel, c -> new Int2ObjectOpenHashMap<>()).computeIfAbsent(frequency, f -> new ArrayList<>());
        if (!list.contains(tile)) {
            list.add(tile);
        }
    }

    static void remove(TileTesseract tile, String channel, int frequency) {

        Int2ObjectMap<List<TileTesseract>> map = LINKS.get(channel);
        if (map == null) {
            return;
        }
        List<TileTesseract> list = map.get(frequency);
        if (list == null) {
            return;
        }
        list.remove(tile);
        if (list.isEmpty()) {
            map.remove(frequency);
            if (map.isEmpty()) {
                LINKS.remove(channel);
            }
        }
    }

    /** Every loaded Tesseract tuned to {@code frequency} on {@code channel}, in registration order. */
    public static List<TileTesseract> linked(String channel, int frequency) {

        Int2ObjectMap<List<TileTesseract>> map = LINKS.get(channel);
        if (map == null) {
            return Collections.emptyList();
        }
        List<TileTesseract> list = map.get(frequency);
        return list == null ? Collections.emptyList() : List.copyOf(list);
    }

    /** The Tesseracts that would take {@code resource} sent by {@code sender} now (never the sender itself). */
    static List<TileTesseract> receivers(TileTesseract sender, Resource resource) {

        List<TileTesseract> list = new ArrayList<>();
        for (TileTesseract tile : linked(sender.channel(), sender.getFrequency())) {
            if (tile != sender && tile.canReceive(resource)) {
                list.add(tile);
            }
        }
        return list;
    }

    /** Starts a send of {@code resource}; false if one is already running (the send must then move nothing). */
    static boolean enter(Resource resource) {

        if (SENDING[resource.ordinal()] > 0) {
            return false;
        }
        ++SENDING[resource.ordinal()];
        return true;
    }

    static void exit(Resource resource) {

        --SENDING[resource.ordinal()];
    }

    /** Forgets every Tesseract (server stop). */
    public static void clear() {

        LINKS.clear();
        java.util.Arrays.fill(SENDING, 0);
    }

    /** Number of registered Tesseracts (GameTests). */
    public static int size() {

        int size = 0;
        for (Int2ObjectMap<List<TileTesseract>> map : LINKS.values()) {
            for (List<TileTesseract> list : map.values()) {
                size += list.size();
            }
        }
        return size;
    }

}
