package moze_intel.projecte.emc;

import com.mojang.logging.LogUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic;
import moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector;
import moze_intel.projecte.api.mapper.generator.IValueGenerator;
import moze_intel.projecte.emc.collector.RecordingCollector;
import moze_intel.projecte.emc.collector.RecordingCollector.RecordedConversion;
import moze_intel.projecte.emc.mappers.PackEMCMapper;
import org.apache.commons.math3.fraction.BigFraction;
import org.slf4j.Logger;

/**
 * Port addition, not in upstream ProjectE. Adds a pack's EMC values ({@link PackEMCMapper}) only where ProjectE has none of
 * its own, without changing any value ProjectE computes and without opening a loop ProjectE's graph can see.
 * <ol>
 *     <li>Map everything the other mappers collected, as upstream does.</li>
 *     <li>Offer pack values only for items that mapping left without a value, and map again with every value from step 1
 *     pinned, so pack values can price new items but never lower an existing one.</li>
 *     <li>Where a recorded conversion now makes a pinned item from new items for less than the pinned value (buy the new
 *     items, craft, sell at a profit), drop every pack value those new items were priced from and repeat step 2.</li>
 * </ol>
 * If no loop-free result is reached within {@link #MAX_PASSES}, the step 1 values are used.
 */
public final class PackValueFiller {

	public static final int MAX_PASSES = 8;
	//Not PECore.LOGGER: this class also runs in JUnit, where PECore cannot initialise
	private static final Logger LOGGER = LogUtils.getLogger();

	/**
	 * @param generator The fractional generator, such as the {@link SimpleGraphMapper} itself: values below one EMC still
	 *                  matter when checking what a conversion costs.
	 */
	public record Graph<T, A extends IValueArithmetic<?>>(IExtendedMappingCollector<T, Long, A> collector, IValueGenerator<T, BigFraction> generator) {
	}

	/**
	 * Values truncated as {@code BigFractionToLongGenerator} does, and the items worth more than zero but less than one EMC.
	 */
	private record Generated<T>(Map<T, Long> values, Set<T> belowOne) {

		static <T> Generated<T> of(IValueGenerator<T, BigFraction> generator) {
			Map<T, Long> values = new HashMap<>();
			Set<T> belowOne = new HashSet<>();
			generator.generateValues().forEach((item, value) -> {
				long whole = value.longValue();
				if (whole > 0) {
					values.put(item, whole);
				} else if (value.compareTo(BigFraction.ZERO) > 0) {
					belowOne.add(item);
				}
			});
			return new Generated<>(values, belowOne);
		}
	}

	public record Result<T>(Map<T, Long> values, Set<T> offered, Set<T> used, Set<T> dropped, int passes) {
	}

	private PackValueFiller() {
	}

	/**
	 * @param logExploits Whether ProjectE's exploit log is on. It is left on for the first mapping only: later passes pin
	 *                    those values, so they would repeat its warnings, and loops through pack values are removed here.
	 */
	public static <T, A extends IValueArithmetic<?>> Result<T> generate(RecordingCollector<T, A> recorded, Supplier<Graph<T, A>> newGraph, Map<T, Long> pack,
			T unit, boolean logExploits) {
		try {
			SimpleGraphMapper.setLogFoundExploits(logExploits);
			return generateQuietly(recorded, newGraph, pack, unit);
		} finally {
			SimpleGraphMapper.setLogFoundExploits(logExploits);
		}
	}

	private static <T, A extends IValueArithmetic<?>> Result<T> generateQuietly(RecordingCollector<T, A> recorded, Supplier<Graph<T, A>> newGraph,
			Map<T, Long> pack, T unit) {
		Graph<T, A> base = newGraph.get();
		recorded.replay(base.collector());
		base.collector().finishCollection();
		Map<T, Long> own = Generated.of(base.generator()).values();
		SimpleGraphMapper.setLogFoundExploits(false);
		//The generated values leave free items out, so they look unpriced; keep them apart as zero-cost ingredients
		Set<T> free = freeItems(recorded, own);

		Map<T, Long> candidates = new LinkedHashMap<>();
		pack.forEach((item, value) -> {
			if (value > 0 && own.getOrDefault(item, 0L) <= 0 && !free.contains(item)) {
				candidates.put(item, value);
			}
		});
		Set<T> offered = Set.copyOf(candidates.keySet());
		Set<T> dropped = new HashSet<>();
		if (candidates.isEmpty()) {
			return new Result<>(own, offered, Set.of(), dropped, 1);
		}
		for (int pass = 2; pass <= MAX_PASSES + 1; pass++) {
			Graph<T, A> graph = newGraph.get();
			recorded.replay(graph.collector());
			own.forEach((item, value) -> {
				//An after-value is not pinned: setValueBefore would make it propagate and clear the replayed after-value
				//Items with a before-value get it again from the replay; setting it twice would only log an overwrite
				if (value > 0 && !recorded.getValuesAfter().contains(item) && !recorded.getValuesBefore().contains(item)) {
					graph.collector().setValueBefore(item, value);
				}
			});
			PackEMCMapper.addValues(graph.collector(), unit, candidates);
			graph.collector().finishCollection();
			Generated<T> generated = Generated.of(graph.generator());
			Map<T, Long> values = generated.values();
			Set<T> usable = new HashSet<>(free);
			usable.addAll(generated.belowOne());
			Set<T> culprits = findLoopSources(recorded.getConversions(), own, values, candidates.keySet(), usable);
			if (culprits.isEmpty()) {
				Set<T> used = new HashSet<>();
				for (T item : candidates.keySet()) {
					if (values.getOrDefault(item, 0L) > 0) {
						used.add(item);
					}
				}
				return new Result<>(values, offered, used, dropped, pass);
			}
			LOGGER.debug("PackValueFiller: pass {} dropped {} pack values that let pinned items be made at a profit: {}", pass, culprits.size(), culprits);
			culprits.forEach(candidates::remove);
			dropped.addAll(culprits);
			if (candidates.isEmpty()) {
				return new Result<>(own, offered, Set.of(), dropped, pass);
			}
		}
		LOGGER.error("PackValueFiller: pack values still opened EMC loops after {} passes; using ProjectE's own values only", MAX_PASSES);
		return new Result<>(own, offered, Set.of(), dropped, MAX_PASSES + 1);
	}

	/**
	 * Pack values behind any conversion through newly valued items that returns more than it costs: an item ProjectE valued on
	 * its own made for less than that value, or returned containers worth more than the ingredients.
	 */
	/**
	 * @param costless Items usable at (almost) no cost: free items, and items worth less than one EMC, which the long values
	 *                 leave out
	 */
	static <T> Set<T> findLoopSources(List<RecordedConversion<T>> conversions, Map<T, Long> own, Map<T, Long> values, Set<T> pack, Set<T> costless) {
		Map<T, List<RecordedConversion<T>>> producers = new HashMap<>();
		for (RecordedConversion<T> conversion : conversions) {
			producers.computeIfAbsent(conversion.output(), k -> new ArrayList<>()).add(conversion);
		}
		Set<T> culprits = new HashSet<>();
		for (RecordedConversion<T> conversion : conversions) {
			//An output ProjectE did not value earns nothing, but the conversion can still profit from its refunds
			long outputValue = Math.max(0, own.getOrDefault(conversion.output(), 0L));
			long cost = 0;
			long refund = 0;
			boolean priced = true;
			List<T> newIngredients = new ArrayList<>();
			for (Map.Entry<T, Integer> ingredient : conversion.ingredients().entrySet()) {
				long value = values.getOrDefault(ingredient.getKey(), 0L);
				int amount = ingredient.getValue();
				if (value <= 0 && costless.contains(ingredient.getKey())) {
					//Free ingredients cost nothing, and ones below one EMC next to nothing; neither refunds anything
					continue;
				}
				if (amount > 0 && value <= 0) {
					//An unpriced ingredient makes the conversion unusable
					priced = false;
					break;
				}
				if (amount == 0 || value <= 0) {
					//A returned container without a value refunds nothing
					continue;
				}
				//Returned containers (negative amounts) are refunded at their value, lowering the net cost
				long part = saturatedMultiply(value, Math.abs((long) amount));
				if (amount > 0) {
					cost = saturatedAdd(cost, part);
				} else {
					refund = saturatedAdd(refund, part);
				}
				if (own.getOrDefault(ingredient.getKey(), 0L) <= 0) {
					newIngredients.add(ingredient.getKey());
				}
			}
			//Refunds are totalled apart from costs so the ingredients' order cannot change the result
			long earned = saturatedAdd(refund, saturatedMultiply(outputValue, conversion.outnumber()));
			if (priced && !newIngredients.isEmpty() && earned > 0 && cost < earned) {
				culprits.addAll(packSources(newIngredients, producers, own, values, pack));
			}
		}
		return culprits;
	}

	/**
	 * Items set free, and items without a value of their own that a conversion makes from free ingredients alone, as
	 * {@link SimpleGraphMapper} treats them.
	 */
	static <T> Set<T> freeItems(RecordingCollector<T, ?> recorded, Map<T, Long> own) {
		Set<T> free = new HashSet<>(recorded.getFree());
		boolean changed = !free.isEmpty();
		while (changed) {
			changed = false;
			for (RecordedConversion<T> conversion : recorded.getConversions()) {
				T output = conversion.output();
				if (free.contains(output) || own.getOrDefault(output, 0L) > 0 || conversion.ingredients().isEmpty()) {
					continue;
				}
				boolean allFree = conversion.ingredients().entrySet().stream().allMatch(e -> e.getValue() <= 0 || free.contains(e.getKey()));
				if (allFree && free.add(output)) {
					changed = true;
				}
			}
		}
		return free;
	}

	/**
	 * Every pack-valued item a newly valued item could have been priced from, following conversions through newly valued items.
	 */
	private static <T> Set<T> packSources(List<T> start, Map<T, List<RecordedConversion<T>>> producers, Map<T, Long> own, Map<T, Long> values, Set<T> pack) {
		Set<T> sources = new HashSet<>();
		Set<T> seen = new HashSet<>();
		Deque<T> queue = new ArrayDeque<>(start);
		while (!queue.isEmpty()) {
			T item = queue.poll();
			if (!seen.add(item)) {
				continue;
			}
			if (pack.contains(item)) {
				sources.add(item);
			}
			for (RecordedConversion<T> conversion : producers.getOrDefault(item, List.of())) {
				for (T ingredient : conversion.ingredients().keySet()) {
					if (own.getOrDefault(ingredient, 0L) <= 0 && values.getOrDefault(ingredient, 0L) > 0) {
						queue.add(ingredient);
					}
				}
			}
		}
		return sources;
	}

	private static long saturatedAdd(long a, long b) {
		long sum = a + b;
		return ((a ^ sum) & (b ^ sum)) < 0 ? Long.MAX_VALUE : sum;
	}

	private static long saturatedMultiply(long a, long b) {
		long high = Math.multiplyHigh(a, b);
		long low = a * b;
		return (high == 0 && low >= 0) ? low : Long.MAX_VALUE;
	}
}
