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
	 * Values truncated as {@code BigFractionToLongGenerator} does, and every positive value as calculated, fractions included.
	 */
	private record Generated<T>(Map<T, Long> values, Map<T, BigFraction> exact) {

		static <T> Generated<T> of(IValueGenerator<T, BigFraction> generator) {
			Map<T, Long> values = new HashMap<>();
			Map<T, BigFraction> exact = new HashMap<>();
			generator.generateValues().forEach((item, value) -> {
				if (value.compareTo(BigFraction.ZERO) > 0) {
					exact.put(item, value);
					long whole = value.longValue();
					if (whole > 0) {
						values.put(item, whole);
					}
				}
			});
			return new Generated<>(values, exact);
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
			Set<T> culprits = findLoopSources(recorded.getConversions(), own, generated.exact(), candidates.keySet(), free);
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
	 *
	 * @param values Every positive value as calculated, fractions included: an ingredient worth less than one EMC still costs
	 *               its fraction
	 * @param free   Items usable at no cost, which the generated values leave out
	 */
	static <T> Set<T> findLoopSources(List<RecordedConversion<T>> conversions, Map<T, Long> own, Map<T, BigFraction> values, Set<T> pack, Set<T> free) {
		Map<T, List<RecordedConversion<T>>> producers = new HashMap<>();
		for (RecordedConversion<T> conversion : conversions) {
			producers.computeIfAbsent(conversion.output(), k -> new ArrayList<>()).add(conversion);
		}
		Set<T> culprits = new HashSet<>();
		for (RecordedConversion<T> conversion : conversions) {
			//An output ProjectE did not value earns nothing, but the conversion can still profit from its refunds
			long outputValue = Math.max(0, own.getOrDefault(conversion.output(), 0L));
			BigFraction cost = BigFraction.ZERO;
			//Refunds are totalled apart from costs so the ingredients' order cannot change the result
			BigFraction earned = new BigFraction(outputValue).multiply(conversion.outnumber());
			boolean priced = true;
			List<T> newIngredients = new ArrayList<>();
			for (Map.Entry<T, Integer> ingredient : conversion.ingredients().entrySet()) {
				BigFraction value = values.get(ingredient.getKey());
				int amount = ingredient.getValue();
				if (value == null) {
					if (amount > 0 && !free.contains(ingredient.getKey())) {
						//An unpriced ingredient makes the conversion unusable
						priced = false;
						break;
					}
					//Free ingredients cost nothing; returned containers without a value refund nothing
					continue;
				}
				if (amount > 0) {
					cost = cost.add(value.multiply(amount));
				} else if (amount < 0) {
					//Returned containers (negative amounts) are refunded at their value
					earned = earned.add(value.multiply(-amount));
				}
				if (own.getOrDefault(ingredient.getKey(), 0L) <= 0) {
					newIngredients.add(ingredient.getKey());
				}
			}
			if (priced && !newIngredients.isEmpty() && earned.compareTo(BigFraction.ZERO) > 0 && cost.compareTo(earned) < 0) {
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
	private static <T> Set<T> packSources(List<T> start, Map<T, List<RecordedConversion<T>>> producers, Map<T, Long> own, Map<T, BigFraction> values, Set<T> pack) {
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
					if (own.getOrDefault(ingredient, 0L) <= 0 && values.containsKey(ingredient)) {
						queue.add(ingredient);
					}
				}
			}
		}
		return sources;
	}
}
