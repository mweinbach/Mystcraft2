package cofh.lib.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Builds a {@link ConfigSpec}: nested sections, comments and typed values with ranges.
 */
public class ConfigBuilder {

    private final List<String> currentPath = new ArrayList<>();
    private final List<ConfigValue<?>> values = new ArrayList<>();
    private final Map<List<String>, String> sectionComments = new LinkedHashMap<>();
    private String pendingComment;

    public ConfigBuilder comment(String... lines) {

        pendingComment = String.join("\n", lines);
        return this;
    }

    public ConfigBuilder push(String section) {

        currentPath.addAll(Arrays.asList(section.split("\\.")));
        if (pendingComment != null) {
            sectionComments.put(List.copyOf(currentPath), pendingComment);
            pendingComment = null;
        }
        return this;
    }

    public ConfigBuilder pop() {

        return pop(1);
    }

    public ConfigBuilder pop(int count) {

        if (count > currentPath.size()) {
            throw new IllegalStateException("Attempted to pop " + count + " sections from " + currentPath);
        }
        for (int i = 0; i < count; ++i) {
            currentPath.remove(currentPath.size() - 1);
        }
        return this;
    }

    public ConfigValue<Boolean> define(String name, boolean defaultValue) {

        return define(name, () -> defaultValue);
    }

    @SuppressWarnings ("unchecked")
    public <T> ConfigValue<T> define(String name, T defaultValue) {

        if (defaultValue instanceof Supplier<?> supplier) {
            return define(name, (Supplier<T>) supplier);
        }
        return define(name, () -> defaultValue);
    }

    @SuppressWarnings ("unchecked")
    public <T> ConfigValue<T> define(String name, Supplier<T> defaultValue) {

        Class<?> type = defaultValue.get().getClass();
        Function<Object, T> corrector;
        if (defaultValue.get() instanceof Boolean) {
            corrector = raw -> raw instanceof Boolean ? (T) raw : null;
        } else if (defaultValue.get() instanceof List<?>) {
            corrector = raw -> raw instanceof List<?> list ? (T) new ArrayList<>(list) : null;
        } else if (defaultValue.get() instanceof Number) {
            corrector = raw -> raw instanceof Number number ? (T) convert(number, type) : null;
        } else {
            corrector = raw -> type.isInstance(raw) ? (T) raw : null;
        }
        return add(name, defaultValue, corrector);
    }

    public ConfigValue<Integer> defineInRange(String name, int defaultValue, int min, int max) {

        return defineInRange(name, () -> defaultValue, min, max);
    }

    public ConfigValue<Integer> defineInRange(String name, Supplier<Integer> defaultValue, int min, int max) {

        return add(name, rangeComment(min, max), defaultValue, raw -> raw instanceof Number number && number.longValue() >= min && number.longValue() <= max ? number.intValue() : null);
    }

    public ConfigValue<Long> defineInRange(String name, long defaultValue, long min, long max) {

        return add(name, rangeComment(min, max), () -> defaultValue, raw -> raw instanceof Number number && number.longValue() >= min && number.longValue() <= max ? number.longValue() : null);
    }

    public ConfigValue<Double> defineInRange(String name, double defaultValue, double min, double max) {

        return defineInRange(name, () -> defaultValue, min, max);
    }

    public ConfigValue<Double> defineInRange(String name, Supplier<Double> defaultValue, double min, double max) {

        return add(name, rangeComment(min, max), defaultValue, raw -> raw instanceof Number number && number.doubleValue() >= min && number.doubleValue() <= max ? number.doubleValue() : null);
    }

    public ConfigSpec build() {

        if (!currentPath.isEmpty()) {
            throw new IllegalStateException("Config sections were left open: " + currentPath);
        }
        return new ConfigSpec(List.copyOf(values), Map.copyOf(sectionComments));
    }

    private static String rangeComment(Object min, Object max) {

        return "Range: " + min + " ~ " + max;
    }

    private <T> ConfigValue<T> add(String name, Supplier<T> defaultValue, Function<Object, T> corrector) {

        return add(name, null, defaultValue, corrector);
    }

    private <T> ConfigValue<T> add(String name, String rangeText, Supplier<T> defaultValue, Function<Object, T> corrector) {

        List<String> path = new ArrayList<>(currentPath);
        path.add(name);
        String comment = pendingComment;
        if (rangeText != null) {
            comment = comment == null ? rangeText : comment + "\n" + rangeText;
        }
        pendingComment = null;
        ConfigValue<T> value = new ConfigValue<>(path, comment, defaultValue, corrector);
        values.add(value);
        return value;
    }

    private static Object convert(Number number, Class<?> type) {

        if (type == Integer.class) {
            return number.intValue();
        }
        if (type == Long.class) {
            return number.longValue();
        }
        if (type == Float.class) {
            return number.floatValue();
        }
        if (type == Double.class) {
            return number.doubleValue();
        }
        return number;
    }

}
