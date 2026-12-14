package moze_intel.projecte.emc;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic;
import moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic;
import moze_intel.projecte.emc.collector.LongToBigFractionCollector;
import moze_intel.projecte.emc.collector.RecordingCollector;
import org.apache.commons.math3.fraction.BigFraction;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Port test for {@link PackValueFiller}, which is not in upstream ProjectE.
 */
@DisplayName("Test filling ProjectE's gaps with pack values")
class PackValueFillerTest {

	private static final String UNIT = "FAKE|unit";

	private RecordingCollector<String, IValueArithmetic<BigFraction>> recorder;

	@BeforeEach
	void setup() {
		recorder = new RecordingCollector<>(new HiddenBigFractionArithmetic());
	}

	private static PackValueFiller.Graph<String, IValueArithmetic<BigFraction>> newGraph() {
		SimpleGraphMapper<String, BigFraction, IValueArithmetic<BigFraction>> graph = new SimpleGraphMapper<>(new HiddenBigFractionArithmetic());
		return new PackValueFiller.Graph<>(new LongToBigFractionCollector<>(graph), graph);
	}

	private static Map<String, Integer> ingredients(Object... pairs) {
		Map<String, Integer> map = new HashMap<>();
		for (int i = 0; i < pairs.length; i += 2) {
			map.put((String) pairs[i], (Integer) pairs[i + 1]);
		}
		return map;
	}

	private PackValueFiller.Result<String> fill(Map<String, Long> pack) {
		return PackValueFiller.generate(recorder, PackValueFillerTest::newGraph, pack, UNIT, false);
	}

	@Test
	@DisplayName("Pack values fill only unvalued items, and never change ProjectE's own values")
	void fillsOnlyGaps() {
		recorder.setValueBefore("copper", 128L);
		recorder.setValueBefore("zinc", 32L);
		recorder.addConversion(1, "brass", ingredients("zinc", 2));
		recorder.addConversion(1, "belt", ingredients("rubber", 3));
		Map<String, Long> pack = new LinkedHashMap<>();
		pack.put("brass", 288L);
		pack.put("copper", 1L);
		pack.put("rubber", 32L);
		PackValueFiller.Result<String> result = fill(pack);
		Assertions.assertEquals(64L, result.values().get("brass"));
		Assertions.assertEquals(128L, result.values().get("copper"));
		Assertions.assertEquals(32L, result.values().get("rubber"));
		Assertions.assertEquals(96L, result.values().get("belt"));
		Assertions.assertEquals(Set.of("rubber"), result.offered());
		Assertions.assertEquals(Set.of("rubber"), result.used());
		Assertions.assertTrue(result.dropped().isEmpty());
	}

	@Test
	@DisplayName("A pack value that makes a valued item at a profit is dropped")
	void dropsDirectLoop() {
		recorder.setValueBefore("bronze_ingot", 160L);
		recorder.addConversion(1, "bronze_ingot", ingredients("bronze_nugget", 9));
		recorder.addConversion(1, "gear", ingredients("rubber", 2));
		Map<String, Long> pack = new LinkedHashMap<>();
		pack.put("bronze_nugget", 1L);
		pack.put("rubber", 32L);
		PackValueFiller.Result<String> result = fill(pack);
		Assertions.assertNull(result.values().get("bronze_nugget"));
		Assertions.assertEquals(160L, result.values().get("bronze_ingot"));
		Assertions.assertEquals(64L, result.values().get("gear"));
		Assertions.assertEquals(Set.of("bronze_nugget"), result.dropped());
		Assertions.assertEquals(Set.of("rubber"), result.used());
	}

	@Test
	@DisplayName("A loop through items priced from pack values drops the pack values behind them")
	void dropsIndirectLoop() {
		recorder.setValueBefore("ingot", 100L);
		recorder.addConversion(2, "dust", ingredients("raw", 1));
		recorder.addConversion(1, "ingot", ingredients("dust", 1));
		Map<String, Long> pack = Map.of("raw", 10L);
		PackValueFiller.Result<String> result = fill(pack);
		Assertions.assertNull(result.values().get("raw"));
		Assertions.assertNull(result.values().get("dust"));
		Assertions.assertEquals(100L, result.values().get("ingot"));
		Assertions.assertEquals(Set.of("raw"), result.dropped());
	}

	@Test
	@DisplayName("A pack value that only makes a valued item at a loss is kept")
	void keepsFairValues() {
		recorder.setValueBefore("ingot", 100L);
		recorder.addConversion(1, "ingot", ingredients("ore_chunk", 1));
		PackValueFiller.Result<String> result = fill(Map.of("ore_chunk", 150L));
		Assertions.assertEquals(150L, result.values().get("ore_chunk"));
		Assertions.assertEquals(100L, result.values().get("ingot"));
		Assertions.assertTrue(result.dropped().isEmpty());
	}

	@Test
	@DisplayName("A refunded container counts against the cost of a conversion")
	void dropsLoopThroughReturnedContainer() {
		recorder.setValueBefore("cake", 100L);
		recorder.setValueBefore("bucket", 10L);
		recorder.addConversion(1, "cake", ingredients("milk_bucket", 1, "bucket", -1));
		PackValueFiller.Result<String> result = fill(Map.of("milk_bucket", 50L));
		Assertions.assertNull(result.values().get("milk_bucket"));
		Assertions.assertEquals(100L, result.values().get("cake"));
		Assertions.assertEquals(Set.of("milk_bucket"), result.dropped());
	}

	@Test
	@DisplayName("Values set after the calculation still do not propagate once pack values are added")
	void keepsAfterValuesNonPropagating() {
		recorder.setValueBefore("a", 1L);
		recorder.setValueBefore("b", 0L);
		recorder.setValueAfter("b", 20L);
		recorder.addConversion(1, "c", ingredients("b", 2));
		recorder.addConversion(1, "d", ingredients("rubber", 1));
		PackValueFiller.Result<String> result = fill(Map.of("rubber", 5L));
		Assertions.assertEquals(20L, result.values().get("b"));
		Assertions.assertNull(result.values().get("c"));
		Assertions.assertEquals(5L, result.values().get("d"));
	}

	@Test
	@DisplayName("A refund lowers the cost whatever order the ingredients come in")
	void refundIndependentOfOrder() {
		recorder.setValueBefore("bucket", 10L);
		recorder.setValueBefore("a_out", 100L);
		recorder.setValueBefore("z_out", 100L);
		recorder.addConversion(1, "a_out", ingredients("a_filled", 1, "bucket", -1));
		recorder.addConversion(1, "z_out", ingredients("z_filled", 1, "bucket", -1));
		Map<String, Long> pack = new LinkedHashMap<>();
		pack.put("a_filled", 105L);
		pack.put("z_filled", 105L);
		PackValueFiller.Result<String> result = fill(pack);
		Assertions.assertEquals(Set.of("a_filled", "z_filled"), result.dropped());
	}

	@Test
	@DisplayName("A returned container worth more than the ingredients is dropped even when the output has no value")
	void dropsProfitableRefundWithUnvaluedOutput() {
		recorder.setValueBefore("water", 10L);
		recorder.addConversion(1, "mystery", ingredients("water", 1, "flask", -1));
		PackValueFiller.Result<String> result = fill(Map.of("flask", 20L));
		Assertions.assertNull(result.values().get("flask"));
		Assertions.assertEquals(Set.of("flask"), result.dropped());
	}

	@Test
	@DisplayName("Free ingredients count as zero cost when looking for loops")
	void dropsLoopThroughFreeIngredient() {
		recorder.setValueBefore("water", moze_intel.projecte.utils.Constants.FREE_ARITHMETIC_VALUE);
		recorder.setValueBefore("concrete", 100L);
		recorder.addConversion(1, "concrete", ingredients("water", 1, "powder", 1));
		Map<String, Long> pack = new LinkedHashMap<>();
		pack.put("powder", 10L);
		pack.put("water", 5L);
		PackValueFiller.Result<String> result = fill(pack);
		Assertions.assertEquals(Set.of("powder"), result.offered());
		Assertions.assertEquals(Set.of("powder"), result.dropped());
		Assertions.assertEquals(100L, result.values().get("concrete"));
	}

	@Test
	@DisplayName("Ingredients worth less than one EMC still count when looking for loops")
	void dropsLoopThroughSubOneIngredient() {
		recorder.setValueBefore("cobble", 1L);
		recorder.addConversion(2, "slab", ingredients("cobble", 1));
		recorder.setValueBefore("machine", 100L);
		recorder.addConversion(1, "machine", ingredients("slab", 2, "circuit", 1));
		PackValueFiller.Result<String> result = fill(Map.of("circuit", 10L));
		Assertions.assertEquals(Set.of("circuit"), result.dropped());
	}

	@Test
	@DisplayName("Ingredients worth less than one EMC cost their fraction, so a fair recipe keeps its pack value")
	void keepsFairRecipeWithSubOneIngredients() {
		recorder.setValueBefore("cobble", 1L);
		recorder.addConversion(2, "slab", ingredients("cobble", 1));
		recorder.setValueBefore("step", 2L);
		recorder.addConversion(1, "step", ingredients("slab", 3, "pebble", 1));
		PackValueFiller.Result<String> result = fill(Map.of("pebble", 1L));
		Assertions.assertTrue(result.dropped().isEmpty());
		Assertions.assertEquals(1L, result.values().get("pebble"));
	}
}
