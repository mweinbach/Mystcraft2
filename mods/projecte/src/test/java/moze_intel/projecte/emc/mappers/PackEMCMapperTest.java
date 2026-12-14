package moze_intel.projecte.emc.mappers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic;
import moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector;
import moze_intel.projecte.api.mapper.generator.IValueGenerator;
import moze_intel.projecte.emc.SimpleGraphMapper;
import moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic;
import moze_intel.projecte.emc.collector.LongToBigFractionCollector;
import moze_intel.projecte.emc.generator.BigFractionToLongGenerator;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.math3.fraction.BigFraction;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Port test for {@link PackEMCMapper}, which is not in upstream ProjectE.
 */
@DisplayName("Test the pack EMC table import")
class PackEMCMapperTest {

	private static final String TABLE = """
			{
			  "minecraft:diamond": 8192,
			  "projecte:dark_matter": 139264,
			  "itemalchemy:philosopher_stone": 5000,
			  "mekanism:ingot_osmium": 512,
			  "create:brass_ingot": 288,
			  "techreborn:rubber": 32,
			  "techreborn:unknown_item": 7,
			  "#c:tin_ingots": 256,
			  "create:fractional": 1.5,
			  "create:zero": 0,
			  "create:huge": 3000000000,
			  "create:text": "12",
			  "not an id": 4,
			  "create:with_nbt{a:1}": 9
			}""";

	private static ResourceLocation id(String id) {
		return new ResourceLocation(id);
	}

	@Test
	@DisplayName("Only registered items of mods without ProjectE data are imported")
	void selectsOnlyNonNativeRegisteredItems() {
		JsonObject table = JsonParser.parseString(TABLE).getAsJsonObject();
		Set<String> nativeNamespaces = Set.of("mekanism");
		Map<ResourceLocation, Long> selected = PackEMCMapper.select(table, namespace -> !nativeNamespaces.contains(namespace),
				item -> !item.equals(id("techreborn:unknown_item")));
		Map<ResourceLocation, Long> expected = new LinkedHashMap<>();
		expected.put(id("create:brass_ingot"), 288L);
		expected.put(id("techreborn:rubber"), 32L);
		Assertions.assertEquals(expected, selected);
	}

	@Test
	@DisplayName("A pack value is an upper bound: a cheaper recipe wins, and it prices what it is used in")
	void packValueIsAnUpperBound() {
		SimpleGraphMapper<String, BigFraction, IValueArithmetic<BigFraction>> graph = new SimpleGraphMapper<>(new HiddenBigFractionArithmetic());
		IValueGenerator<String, Long> generator = new BigFractionToLongGenerator<>(graph);
		IExtendedMappingCollector<String, Long, IValueArithmetic<BigFraction>> collector = new LongToBigFractionCollector<>(graph);
		collector.setValueBefore("copper", 128L);
		collector.setValueBefore("zinc", 32L);
		// Brass is mixed from copper and zinc by a machine ProjectE cannot see, but has a cheaper crafting recipe here
		collector.addConversion(1, "brass", new HashMap<>(Map.of("zinc", 2)));
		// Rubber has no recipe at all; a belt is crafted from it
		collector.addConversion(1, "belt", new HashMap<>(Map.of("rubber", 3)));
		Map<String, Long> pack = new LinkedHashMap<>();
		pack.put("brass", 288L);
		pack.put("rubber", 32L);
		PackEMCMapper.addValues(collector, "FAKE|unit", pack);
		Map<String, Long> values = generator.generateValues();
		Assertions.assertEquals(64L, values.get("brass"));
		Assertions.assertEquals(32L, values.get("rubber"));
		Assertions.assertEquals(96L, values.get("belt"));
		Assertions.assertEquals(128L, values.get("copper"));
	}

	@Test
	@DisplayName("An empty selection adds nothing")
	void emptySelectionAddsNothing() {
		SimpleGraphMapper<String, BigFraction, IValueArithmetic<BigFraction>> graph = new SimpleGraphMapper<>(new HiddenBigFractionArithmetic());
		IValueGenerator<String, Long> generator = new BigFractionToLongGenerator<>(graph);
		IExtendedMappingCollector<String, Long, IValueArithmetic<BigFraction>> collector = new LongToBigFractionCollector<>(graph);
		PackEMCMapper.addValues(collector, "FAKE|unit", Map.<String, Long>of());
		Assertions.assertTrue(generator.generateValues().isEmpty());
	}

	@Test
	@DisplayName("Corrections replace, drop or add pack values, under the same import rules")
	void correctionsApply() {
		Map<ResourceLocation, Long> corrections = PackEMCMapper.parseCorrections(JsonParser.parseString("""
				{
				  "values": {
				    "create:brass_ingot": {"emc": 192, "why": "copper and zinc"},
				    "techreborn:rubber": {"emc": 0, "why": "drop"},
				    "ae2:certus_quartz_crystal": {"emc": 256, "why": "missing from the table"},
				    "minecraft:diamond": {"emc": 1, "why": "never imported"},
				    "mekanism:ingot_osmium": {"emc": 1, "why": "native"},
				    "create:bad": {"emc": 1.5},
				    "create:missing": {"why": "no emc"}
				  }
				}""").getAsJsonObject());
		Assertions.assertEquals(5, corrections.size());
		Map<ResourceLocation, Long> values = new LinkedHashMap<>();
		values.put(id("create:brass_ingot"), 32L);
		values.put(id("techreborn:rubber"), 32L);
		values.put(id("create:zinc_ingot"), 576L);
		int applied = PackEMCMapper.applyCorrections(values, corrections, namespace -> !namespace.equals("mekanism"), item -> true);
		Assertions.assertEquals(3, applied);
		Map<ResourceLocation, Long> expected = new LinkedHashMap<>();
		expected.put(id("create:brass_ingot"), 192L);
		expected.put(id("create:zinc_ingot"), 576L);
		expected.put(id("ae2:certus_quartz_crystal"), 256L);
		Assertions.assertEquals(expected, values);
	}
}
