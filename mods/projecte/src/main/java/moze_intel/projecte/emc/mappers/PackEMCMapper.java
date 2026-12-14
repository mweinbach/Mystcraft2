package moze_intel.projecte.emc.mappers;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.emc.EMCMappingHandler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Port addition, not in upstream ProjectE. Gives items from mods with no ProjectE support a value from the pack's own EMC
 * table, so ProjectE can price what its recipe mappers cannot (raw materials, mob drops and machine-only products of mods
 * that never shipped ProjectE data).
 * <p>
 * The table is a flat {@code {"namespace:item": value}} JSON object. By default it is Item Alchemy's
 * {@code config/itemalchemy/emc_config.json}, which Tekxit 4 ships with values for its own mods whether or not Item
 * Alchemy is enabled. ProjectE's mapping uses these values only for items it cannot value on its own, and drops any that
 * would let an item it does value be crafted at a profit (see {@link moze_intel.projecte.emc.PackValueFiller}). Each is a
 * conversion from a one-EMC fake stack, so a recipe that makes the item for less still wins. These are never imported:
 * <ul>
 *     <li>vanilla, ProjectE and Item Alchemy items (ProjectE's own defaults decide those);</li>
 *     <li>any namespace that ships a {@code pe_custom_conversions} file, as the ports in this repository do, since that
 *     mod prices its items for ProjectE itself;</li>
 *     <li>items that are not registered, values below one, and keys that are tags or carry NBT.</li>
 * </ul>
 * Data packs can correct the table with {@code data/<ns>/pe_pack_emc/*.json} (see {@link #parseCorrections}); the port
 * ships hand-checked corrections for Tekxit 4's table in {@code data/projecte/pe_pack_emc/tekxit4.json}.
 */
@EMCMapper
public class PackEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {

	public static final String DEFAULT_FILE = "itemalchemy/emc_config.json";
	private static final Set<String> NEVER_IMPORTED = Set.of("minecraft", "projecte", "itemalchemy");

	/**
	 * Adds the pack values straight to {@code mapper}, as a plain mapper would. ProjectE's own mapping does not call this:
	 * {@link moze_intel.projecte.emc.EMCMappingHandler} calls {@link #collect} and hands the values to
	 * {@link moze_intel.projecte.emc.PackValueFiller}, which only fills items ProjectE cannot value itself.
	 */
	@Override
	public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, CommentedFileConfig config, ReloadableServerResources serverResources,
			ResourceManager resourceManager) {
		addValues(mapper, unit(), collect(config, resourceManager));
	}

	/**
	 * The fake stack worth one EMC that pack values are converted from.
	 */
	public static NormalizedSimpleStack unit() {
		NSSFake.setCurrentNamespace("packEMC");
		NormalizedSimpleStack unit = NSSFake.create("unit");
		NSSFake.resetNamespace();
		return unit;
	}

	/**
	 * The pack table's values for items of mods without ProjectE data, with the data pack corrections applied.
	 */
	public Map<NormalizedSimpleStack, Long> collect(CommentedFileConfig config, ResourceManager resourceManager) {
		String file = EMCMappingHandler.getOrSetDefault(config, "PackEMCMapper.file", "The pack EMC table PackEMCMapper reads, relative to the config "
																				  + "directory. A flat {\"namespace:item\": emc} JSON object.", DEFAULT_FILE);
		Path path = FabricLoader.getInstance().getConfigDir().resolve(file);
		JsonObject table = readTable(path);
		Set<String> nativeNamespaces = nativeNamespaces(resourceManager);
		Predicate<String> allowedNamespace = namespace -> !nativeNamespaces.contains(namespace);
		Predicate<ResourceLocation> registered = ForgeRegistries.ITEMS::containsKey;
		Map<ResourceLocation, Long> values = table == null ? new LinkedHashMap<>() : select(table, allowedNamespace, registered);
		int fromTable = values.size();
		int corrected = applyCorrections(values, loadCorrections(resourceManager), allowedNamespace, registered);
		Map<NormalizedSimpleStack, Long> items = new LinkedHashMap<>();
		values.forEach((id, value) -> items.put(NSSItem.createItem(id), value));
		PECore.LOGGER.info("PackEMCMapper: {} pack values for items of mods without ProjectE data ({} from {}, {} corrections applied)", items.size(),
				fromTable, table == null ? "no pack table" : path, corrected);
		return items;
	}

	@Nullable
	private static JsonObject readTable(Path path) {
		if (!Files.isRegularFile(path)) {
			PECore.debugLog("PackEMCMapper: no pack EMC table at {}", path);
			return null;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement parsed = JsonParser.parseReader(reader);
			if (parsed.isJsonObject()) {
				return parsed.getAsJsonObject();
			}
			PECore.LOGGER.warn("PackEMCMapper: {} is not a JSON object, skipping it", path);
		} catch (IOException | JsonParseException e) {
			PECore.LOGGER.error("PackEMCMapper: could not read {}", path, e);
		}
		return null;
	}

	/**
	 * Hand-checked corrections from every {@code data/<ns>/pe_pack_emc/*.json}, lowest priority data pack first so a later
	 * one wins. Each file is {@code {"values": {"namespace:item": {"emc": n, "why": "..."}}}}; an {@code emc} of 0 drops
	 * the item's pack value.
	 */
	public static Map<ResourceLocation, Long> loadCorrections(ResourceManager resourceManager) {
		//listResourceStacks orders packs only within one file name, so order every file by its pack's global priority
		List<String> packOrder = resourceManager.listPacks().map(PackResources::getName).toList();
		List<Map.Entry<ResourceLocation, Resource>> files = new ArrayList<>();
		resourceManager.listResourceStacks("pe_pack_emc", name -> name.getPath().endsWith(".json"))
				.forEach((location, stack) -> stack.forEach(resource -> files.add(Map.entry(location, resource))));
		//Stable sort: files from the same pack keep their order
		files.sort(Comparator.comparingInt(file -> packOrder.indexOf(file.getValue().sourcePackId())));
		Map<ResourceLocation, Long> corrections = new LinkedHashMap<>();
		for (Map.Entry<ResourceLocation, Resource> file : files) {
			try (Reader reader = file.getValue().openAsReader()) {
				corrections.putAll(parseCorrections(JsonParser.parseReader(reader)));
			} catch (IOException | JsonParseException | IllegalStateException e) {
				PECore.LOGGER.error("PackEMCMapper: could not read corrections {}", file.getKey(), e);
			}
		}
		return corrections;
	}

	/**
	 * The values of one corrections file, 0 meaning "no pack value". Malformed entries are skipped.
	 */
	public static Map<ResourceLocation, Long> parseCorrections(JsonElement json) {
		Map<ResourceLocation, Long> corrections = new LinkedHashMap<>();
		if (json instanceof JsonObject root && root.get("values") instanceof JsonObject values) {
			for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
				ResourceLocation id = parseItemId(entry.getKey());
				if (id != null && entry.getValue() instanceof JsonObject correction && correction.get("emc") instanceof JsonPrimitive emc && emc.isNumber()) {
					if (emc.getAsDouble() == 0) {
						corrections.put(id, 0L);
					} else {
						Long value = parseValue(emc);
						if (value != null) {
							corrections.put(id, value);
						}
					}
				}
			}
		}
		return corrections;
	}

	/**
	 * Applies corrections to the selected pack values, under the same namespace and registry rules. Returns how many applied.
	 */
	public static int applyCorrections(Map<ResourceLocation, Long> values, Map<ResourceLocation, Long> corrections, Predicate<String> allowedNamespace,
			Predicate<ResourceLocation> registered) {
		int applied = 0;
		for (Map.Entry<ResourceLocation, Long> correction : corrections.entrySet()) {
			ResourceLocation id = correction.getKey();
			if (NEVER_IMPORTED.contains(id.getNamespace()) || !allowedNamespace.test(id.getNamespace()) || !registered.test(id)) {
				continue;
			}
			if (correction.getValue() == 0) {
				values.remove(id);
			} else {
				values.put(id, correction.getValue());
			}
			applied++;
		}
		return applied;
	}

	/**
	 * Namespaces that ship a {@code pe_custom_conversions} file and so price their own items for ProjectE.
	 */
	public static Set<String> nativeNamespaces(ResourceManager resourceManager) {
		Set<String> namespaces = new HashSet<>();
		for (ResourceLocation conversionFile : resourceManager.listResources("pe_custom_conversions", name -> name.getPath().endsWith(".json")).keySet()) {
			namespaces.add(conversionFile.getNamespace());
		}
		return namespaces;
	}

	/**
	 * The entries of a pack table that may be imported, in file order.
	 *
	 * @param allowedNamespace Whether a namespace other than vanilla, ProjectE and Item Alchemy may be imported.
	 * @param registered       Whether an item id is registered.
	 */
	public static Map<ResourceLocation, Long> select(JsonObject table, Predicate<String> allowedNamespace, Predicate<ResourceLocation> registered) {
		Map<ResourceLocation, Long> selected = new LinkedHashMap<>();
		for (Map.Entry<String, JsonElement> entry : table.entrySet()) {
			ResourceLocation id = parseItemId(entry.getKey());
			Long value = parseValue(entry.getValue());
			if (id == null || value == null || NEVER_IMPORTED.contains(id.getNamespace()) || !allowedNamespace.test(id.getNamespace())
				|| !registered.test(id)) {
				continue;
			}
			selected.put(id, value);
		}
		return selected;
	}

	/**
	 * Offers each value as a conversion from {@code unit}, which is worth one, so a cheaper recipe still wins.
	 */
	public static <T> void addValues(IMappingCollector<T, Long> mapper, T unit, Map<T, Long> values) {
		if (values.isEmpty()) {
			return;
		}
		mapper.setValueBefore(unit, 1L);
		values.forEach((item, value) -> {
			//Not Map.of: ProjectE's collector checks containsKey(null), which immutable maps reject
			Map<T, Integer> ingredients = new HashMap<>();
			ingredients.put(unit, value.intValue());
			mapper.addConversion(1, item, ingredients);
		});
	}

	@Nullable
	private static ResourceLocation parseItemId(String key) {
		if (key.isEmpty() || key.startsWith("#") || key.indexOf('{') >= 0 || key.indexOf(':') < 0) {
			return null;
		}
		try {
			return new ResourceLocation(key);
		} catch (ResourceLocationException e) {
			return null;
		}
	}

	/**
	 * A whole value from one up to {@link Integer#MAX_VALUE} (conversion amounts are ints), otherwise {@code null}.
	 */
	@Nullable
	private static Long parseValue(JsonElement element) {
		if (!(element instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
			return null;
		}
		double number = primitive.getAsDouble();
		if (number < 1 || number > Integer.MAX_VALUE || number != Math.floor(number)) {
			return null;
		}
		return (long) number;
	}

	@Override
	public String getName() {
		return "PackEMCMapper";
	}

	@Override
	public String getDescription() {
		return "Port addition: gives items of mods with no ProjectE data that ProjectE cannot value on its own the value in the pack's EMC "
			   + "table (by default Item Alchemy's config/itemalchemy/emc_config.json, which Tekxit 4 ships). Never changes a value ProjectE "
			   + "computes itself, and drops pack values that would let such an item be crafted at a profit.";
	}
}
