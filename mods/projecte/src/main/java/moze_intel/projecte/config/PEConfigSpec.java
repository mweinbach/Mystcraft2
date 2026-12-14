package moze_intel.projecte.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.FileConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/**
 * The layout of one of ProjectE's TOML config files, on Night Config: typed values with defaults, ranges and comments.
 * When a file is loaded, missing or invalid entries are reset to their defaults and the file is rewritten with every
 * comment. Upstream built the same layouts with Forge's {@code ForgeConfigSpec}; the builder keeps its method names.
 */
public class PEConfigSpec {

	private final List<ValueSpec<?>> values;
	private final List<LevelComment> levelComments;
	@Nullable
	private CommentedConfig config;

	private PEConfigSpec(List<ValueSpec<?>> values, List<LevelComment> levelComments) {
		this.values = List.copyOf(values);
		this.levelComments = List.copyOf(levelComments);
	}

	public boolean isLoaded() {
		return config != null;
	}

	/**
	 * Sets the config the values are read from, correcting and saving it first if it is a file with missing or invalid
	 * entries; {@code null} unloads it.
	 */
	void setConfig(@Nullable CommentedConfig config) {
		this.config = config;
		if (config != null && correct(config) > 0 && config instanceof FileConfig fileConfig) {
			fileConfig.save();
		}
		values.forEach(value -> value.configValue.clearCache());
	}

	/**
	 * Resets missing and invalid entries to their defaults and writes every comment. Returns how many entries changed or
	 * gained a comment.
	 */
	int correct(CommentedConfig config) {
		int changes = 0;
		for (ValueSpec<?> value : values) {
			Object raw = config.get(value.path);
			Object corrected = raw == null ? null : value.correct(raw);
			if (corrected == null) {
				config.set(value.path, value.defaultSupplier.get());
				changes++;
			} else if (corrected != raw) {
				config.set(value.path, corrected);
				changes++;
			}
			if (value.comment != null && !value.comment.equals(config.getComment(value.path))) {
				config.setComment(value.path, value.comment);
				changes++;
			}
		}
		//Section comments last, once every section exists
		for (LevelComment levelComment : levelComments) {
			if (config.get(levelComment.path) instanceof Config && !levelComment.comment.equals(config.getComment(levelComment.path))) {
				config.setComment(levelComment.path, levelComment.comment);
				changes++;
			}
		}
		return changes;
	}

	private void save() {
		if (config instanceof FileConfig fileConfig) {
			fileConfig.save();
		}
	}

	private record LevelComment(List<String> path, String comment) {
	}

	private static class ValueSpec<T> {

		private final List<String> path;
		private final Supplier<T> defaultSupplier;
		private final Predicate<Object> validator;
		@Nullable
		private final String comment;
		private final Class<?> clazz;
		private ConfigValue<T> configValue;

		ValueSpec(List<String> path, Supplier<T> defaultSupplier, Predicate<Object> validator, @Nullable String comment, Class<?> clazz) {
			this.path = List.copyOf(path);
			this.defaultSupplier = defaultSupplier;
			this.validator = validator;
			this.comment = comment;
			this.clazz = clazz;
		}

		/**
		 * The value to store for a loaded entry: itself when valid, a converted copy for numbers of another width, or
		 * {@code null} to reset it.
		 */
		@Nullable
		Object correct(Object raw) {
			if (validator.test(raw)) {
				return raw;
			}
			if (raw instanceof Number number) {
				Object converted = null;
				if (clazz == Integer.class && number.longValue() == number.intValue()) {
					converted = number.intValue();
				} else if (clazz == Double.class) {
					converted = number.doubleValue();
				}
				if (converted != null && validator.test(converted)) {
					return converted;
				}
			}
			return null;
		}
	}

	public static class Builder {

		private final List<ValueSpec<?>> values = new ArrayList<>();
		private final List<LevelComment> levelComments = new ArrayList<>();
		private final List<String> currentPath = new ArrayList<>();
		private final List<String> pendingComment = new ArrayList<>();

		public Builder comment(String... comment) {
			pendingComment.addAll(Arrays.asList(comment));
			return this;
		}

		public Builder push(String path) {
			currentPath.addAll(split(path));
			if (!pendingComment.isEmpty()) {
				levelComments.add(new LevelComment(List.copyOf(currentPath), takeComment()));
			}
			return this;
		}

		public Builder pop() {
			if (currentPath.isEmpty()) {
				throw new IllegalStateException("Attempted to pop when no path is pushed");
			}
			currentPath.remove(currentPath.size() - 1);
			return this;
		}

		public ConfigValue<Boolean> define(String path, boolean defaultValue) {
			return add(path, defaultValue, o -> o instanceof Boolean || o instanceof String s && ("true".equalsIgnoreCase(s) || "false".equalsIgnoreCase(s)),
					Boolean.class, raw -> raw instanceof String s ? Boolean.parseBoolean(s) : (Boolean) raw);
		}

		public ConfigValue<Integer> defineInRange(String path, int defaultValue, int min, int max) {
			return add(path, defaultValue, rangeValidator(Integer.class, min, max), Integer.class, raw -> ((Number) raw).intValue());
		}

		public ConfigValue<Double> defineInRange(String path, double defaultValue, double min, double max) {
			return add(path, defaultValue, rangeValidator(Double.class, min, max), Double.class, raw -> ((Number) raw).doubleValue());
		}

		public PEConfigSpec build() {
			PEConfigSpec spec = new PEConfigSpec(values, levelComments);
			values.forEach(value -> value.configValue.spec = spec);
			return spec;
		}

		private <T> ConfigValue<T> add(String path, T defaultValue, Predicate<Object> validator, Class<?> clazz, Function<Object, T> converter) {
			String comment = pendingComment.isEmpty() ? null : takeComment();
			List<String> fullPath = new ArrayList<>(currentPath);
			fullPath.addAll(split(path));
			ValueSpec<T> spec = new ValueSpec<>(fullPath, () -> defaultValue, validator, comment, clazz);
			ConfigValue<T> value = new ConfigValue<>(spec, converter);
			spec.configValue = value;
			values.add(spec);
			return value;
		}

		private <V extends Comparable<? super V>> Predicate<Object> rangeValidator(Class<V> clazz, V min, V max) {
			pendingComment.add(rangeComment(min, max));
			return o -> clazz.isInstance(o) && clazz.cast(o).compareTo(min) >= 0 && clazz.cast(o).compareTo(max) <= 0;
		}

		private static String rangeComment(Object min, Object max) {
			boolean noMin = min.equals(Integer.MIN_VALUE) || min.equals(-Double.MAX_VALUE);
			boolean noMax = max.equals(Integer.MAX_VALUE) || max.equals(Double.MAX_VALUE);
			if (noMin && noMax) {
				return "Range: any";
			} else if (noMax) {
				return "Range: > " + min;
			} else if (noMin) {
				return "Range: < " + max;
			}
			return "Range: " + min + " ~ " + max;
		}

		private String takeComment() {
			String comment = String.join("\n", pendingComment);
			pendingComment.clear();
			return comment;
		}

		private static List<String> split(String path) {
			return Arrays.asList(path.split("\\."));
		}
	}

	public static class ConfigValue<T> implements Supplier<T> {

		private final ValueSpec<T> valueSpec;
		private final Function<Object, T> converter;
		private PEConfigSpec spec;
		@Nullable
		private T cachedValue;

		private ConfigValue(ValueSpec<T> valueSpec, Function<Object, T> converter) {
			this.valueSpec = valueSpec;
			this.converter = converter;
		}

		public List<String> getPath() {
			return valueSpec.path;
		}

		@Override
		public T get() {
			Objects.requireNonNull(spec, "Cannot get config value before spec is built");
			Config config = spec.config;
			if (config == null) {
				throw new IllegalStateException("Cannot get config value before config is loaded.");
			}
			if (cachedValue == null) {
				Object raw = config.get(valueSpec.path);
				cachedValue = raw == null ? getDefault() : converter.apply(raw);
			}
			return cachedValue;
		}

		public T getDefault() {
			return valueSpec.defaultSupplier.get();
		}

		public void set(T value) {
			Objects.requireNonNull(spec, "Cannot set config value before spec is built");
			Config config = spec.config;
			if (config == null) {
				throw new IllegalStateException("Cannot set config value before config is loaded.");
			}
			config.set(valueSpec.path, value);
			cachedValue = value;
		}

		public void save() {
			spec.save();
		}

		void clearCache() {
			cachedValue = null;
		}
	}
}
