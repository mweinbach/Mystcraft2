package moze_intel.projecte.emc.collector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic;
import moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector;
import moze_intel.projecte.utils.Constants;

/**
 * Port addition, not in upstream ProjectE. Records what the EMC mappers collect so it can be replayed into more than one
 * graph (see {@link moze_intel.projecte.emc.PackValueFiller}), and keeps every conversion for inspection.
 */
public class RecordingCollector<T, A extends IValueArithmetic<?>> extends AbstractMappingCollector<T, Long, A> {

	public record RecordedConversion<T>(int outnumber, T output, Map<T, Integer> ingredients) {
	}

	private final List<Consumer<IExtendedMappingCollector<T, Long, A>>> operations = new ArrayList<>();
	private final List<RecordedConversion<T>> conversions = new ArrayList<>();
	private final Set<T> valuesAfter = new HashSet<>();
	private final Set<T> free = new HashSet<>();
	private final Set<T> valuesBefore = new HashSet<>();

	public RecordingCollector(A defaultArithmetic) {
		super(defaultArithmetic);
	}

	@Override
	public void addConversion(int outnumber, T output, Map<T, Integer> ingredientsWithAmount, A arithmeticForConversion) {
		Map<T, Integer> ingredients = validated(ingredientsWithAmount);
		operations.add(collector -> collector.addConversion(outnumber, output, new HashMap<>(ingredients), arithmeticForConversion));
		conversions.add(new RecordedConversion<>(outnumber, output, Collections.unmodifiableMap(ingredients)));
	}

	@Override
	public void setValueFromConversion(int outnumber, T something, Map<T, Integer> ingredientsWithAmount) {
		Map<T, Integer> ingredients = validated(ingredientsWithAmount);
		operations.add(collector -> collector.setValueFromConversion(outnumber, something, new HashMap<>(ingredients)));
		conversions.add(new RecordedConversion<>(outnumber, something, Collections.unmodifiableMap(ingredients)));
	}

	@Override
	public void setValueBefore(T something, Long value) {
		//MappingCollector.setValueBefore clears an earlier after-value
		valuesAfter.remove(something);
		valuesBefore.add(something);
		if (value != null && value == Constants.FREE_ARITHMETIC_VALUE) {
			free.add(something);
		} else {
			free.remove(something);
		}
		operations.add(collector -> collector.setValueBefore(something, value));
	}

	@Override
	public void setValueAfter(T something, Long value) {
		valuesAfter.add(something);
		operations.add(collector -> collector.setValueAfter(something, value));
	}

	/**
	 * Rejects what {@link MappingCollector} would reject only on replay, so the error stays with the mapper that caused it.
	 */
	private static <T> Map<T, Integer> validated(Map<T, Integer> ingredientsWithAmount) {
		Map<T, Integer> ingredients = new HashMap<>(ingredientsWithAmount);
		if (ingredients.containsValue(null)) {
			throw new IllegalArgumentException("Conversion has an ingredient without an amount: " + ingredients);
		}
		return ingredients;
	}

	/**
	 * Sends everything recorded, in order, to {@code target}. Does not call {@link #finishCollection()} on it.
	 */
	public void replay(IExtendedMappingCollector<T, Long, A> target) {
		for (Consumer<IExtendedMappingCollector<T, Long, A>> operation : operations) {
			operation.accept(target);
		}
	}

	public List<RecordedConversion<T>> getConversions() {
		return Collections.unmodifiableList(conversions);
	}

	/**
	 * Items given a value before the calculation. Replaying sets them again, so they need no pinning.
	 */
	public Set<T> getValuesBefore() {
		return Collections.unmodifiableSet(valuesBefore);
	}

	/**
	 * Items set to the free value: usable in conversions at no cost, but left out of the generated values.
	 */
	public Set<T> getFree() {
		return Collections.unmodifiableSet(free);
	}

	/**
	 * Items whose final value is set after the calculation and must not propagate to what is made from them.
	 */
	public Set<T> getValuesAfter() {
		return Collections.unmodifiableSet(valuesAfter);
	}
}
