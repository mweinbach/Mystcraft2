package dev.icbm.port;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * EMC coverage check (see docs/emc.md). Every registered item must have a decision in
 * emc/values.json and the shipped data must load. With Item Alchemy installed, its live values
 * must equal the expected ones, including the vanilla pack overrides listed under itemalchemy_overrides.
 * With this repository's ProjectE Fabric port installed (-PwithProjectE), its live values must equal the expected
 * ones too, and the wither skeleton skull must carry the loop fix.
 */
public final class EmcAudit {
  private static final Logger LOGGER = LoggerFactory.getLogger("icbm_port/emc");

  private EmcAudit() {}

  public static List<String> run(MinecraftServer server) {
    List<String> failures = new ArrayList<>();
    Set<String> registered = new TreeSet<>();
    for (Identifier id : Registry.ITEM.getIds()) {
      if (id.getNamespace().equals(IcbmPort.MOD_ID)) registered.add(id.toString());
    }
    write("emc-registry.txt", String.join("\n", registered) + "\n");
    for (String directory : List.of("pe_custom_conversions", "default_emcs")) {
      Identifier file = IcbmPort.id(directory + "/" + IcbmPort.MOD_ID + ".json");
      if (server.getResourceManager().getResource(file).isEmpty())
        failures.add("data pack file not loaded: " + file);
    }
    String path = System.getProperty("emc.values");
    if (path == null) {
      failures.add("system property emc.values is not set");
      return report(failures);
    }
    JsonObject items;
    JsonObject overrides;
    try {
      JsonObject values = JsonParser.parseString(Files.readString(Path.of(path))).getAsJsonObject();
      items = values.getAsJsonObject("items");
      overrides = values.has("itemalchemy_overrides") ? values.getAsJsonObject("itemalchemy_overrides") : new JsonObject();
      values.getAsJsonArray("ignored").forEach(id -> registered.remove(id.getAsString()));
    } catch (IOException | RuntimeException e) {
      failures.add("cannot read " + path + ": " + e);
      return report(failures);
    }
    for (String id : registered)
      if (!items.has(id)) failures.add("registered item has neither an EMC value nor an exclusion: " + id);
    for (String id : items.keySet())
      if (!registered.contains(id)) failures.add("EMC data names an unregistered item: " + id);
    Map<String, Long> itemAlchemy = itemAlchemy();
    if (itemAlchemy != null) {
      Map<String, Long> actual = new TreeMap<>();
      for (String id : registered) {
        Long value = itemAlchemy.containsKey(id) ? ((Number) itemAlchemy.get(id)).longValue() : null;
        actual.put(id, value);
        if (!items.has(id)) continue;
        JsonObject expected = items.getAsJsonObject(id);
        long want = expected.has("itemalchemy") ? expected.get("itemalchemy").getAsLong() : 0L;
        if (value == null || value != want)
          failures.add("itemalchemy value for " + id + " is " + (value == null ? "unset" : value) + ", expected " + want);
      }
      // Pack overrides ship in a default_emcs file Item Alchemy must read after its own minecraft.json.
      for (String id : overrides.keySet()) {
        Object live = itemAlchemy.get(id);
        long want = overrides.get(id).getAsLong();
        if (!(live instanceof Number) || ((Number) live).longValue() != want)
          failures.add("itemalchemy override for " + id + " is " + live + ", expected " + want);
      }
      write("emc-actual-itemalchemy.json", new GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(actual) + "\n");
      LOGGER.info("EMC audit compared {} items with itemalchemy", actual.size());
    }
    Function<Item, Long> projectE = projectE();
    if (projectE != null) {
      boolean mekanism = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("mekanism");
      Map<String, Long> actual = new TreeMap<>();
      for (String id : registered) {
        long value = projectE.apply(Registry.ITEM.get(new Identifier(id)));
        actual.put(id, value);
        if (!items.has(id)) continue;
        JsonObject expected = items.getAsJsonObject(id);
        // values.json prices with Mekanism's recipes too; ProjectE only sees the recipes that load, so a run
        // without Mekanism reads the standalone value emc.py records where it differs.
        String key = !mekanism && expected.has("projecte_standalone") ? "projecte_standalone" : "projecte";
        long want = expected.has(key) ? expected.get(key).getAsLong() : 0L;
        // The Oredictionificator exchanges these materials one for one. ProjectE derives
        // steel from loaded recipes and the built-in compatibility pack sets sulfur.
        String equivalent = switch (id) {
          case "icbm_port:sulfur_dust" -> "mekanism:dust_sulfur";
          case "icbm_port:steel_ingot" -> "mekanism:ingot_steel";
          default -> null;
        };
        if (mekanism && equivalent != null) {
          want = projectE.apply(Registry.ITEM.get(new Identifier(equivalent)));
          if (want <= 0) failures.add(equivalent + " has no ProjectE value");
        }
        if (value != want) failures.add("projecte value for " + id + " is " + value + ", expected " + want);
      }
      // ICBM's conversion file fills the skull at a third of a nether star, which closes the Wither loop.
      long skull = projectE.apply(Items.WITHER_SKELETON_SKULL);
      long star = projectE.apply(Items.NETHER_STAR);
      if (skull != 46_422L || 3 * skull < star)
        failures.add("projecte wither skeleton skull is " + skull + " against a nether star of " + star + ", expected 46422");
      write("emc-actual-projecte.json", new GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(actual) + "\n");
      LOGGER.info("EMC audit compared {} items with projecte", actual.size());
    }
    return report(failures);
  }

  /** ProjectE's API, when this repository's ProjectE Fabric port is loaded; 0 means no EMC. */
  private static Function<Item, Long> projectE() {
    try {
      Object proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
      Method value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", Item.class);
      return item -> {
        try {
          return (Long) value.invoke(proxy, item);
        } catch (ReflectiveOperationException e) {
          throw new IllegalStateException(e);
        }
      };
    } catch (ReflectiveOperationException e) {
      return null;
    }
  }

  /** Item Alchemy stores excluded items as 0 and has no entry for items it never valued. */
  @SuppressWarnings("unchecked")
  private static Map<String, Long> itemAlchemy() {
    try {
      return (Map<String, Long>) Class.forName("net.pitan76.itemalchemy.EMCManager").getMethod("getMap").invoke(null);
    } catch (ReflectiveOperationException e) {
      return null;
    }
  }

  private static List<String> report(List<String> failures) {
    failures.forEach(failure -> LOGGER.error("EMC audit: {}", failure));
    return failures;
  }

  private static void write(String name, String text) {
    try {
      Files.writeString(Path.of(name), text);
    } catch (IOException e) {
      LOGGER.warn("Could not write {}", name, e);
    }
  }

  public static String summary(List<String> failures) {
    return failures.size() + " EMC problem(s), first: " + failures.get(0);
  }
}
