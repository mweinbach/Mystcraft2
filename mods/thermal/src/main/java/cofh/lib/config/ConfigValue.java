package cofh.lib.config;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One value of a {@link ConfigSpec}. Reads the default until the spec's file is loaded.
 */
public final class ConfigValue<T> implements Supplier<T> {

    final List<String> path;
    final String comment;
    final Supplier<T> defaultValue;
    final Function<Object, T> corrector;
    private T value;

    ConfigValue(List<String> path, String comment, Supplier<T> defaultValue, Function<Object, T> corrector) {

        this.path = List.copyOf(path);
        this.comment = comment;
        this.defaultValue = defaultValue;
        this.corrector = corrector;
    }

    @Override
    public T get() {

        return value != null ? value : defaultValue.get();
    }

    public T getDefault() {

        return defaultValue.get();
    }

    public List<String> getPath() {

        return path;
    }

    public void set(T value) {

        this.value = value;
    }

    /**
     * Converts a raw value read from the file, or returns null if it is unusable and the default should be written.
     */
    T correct(Object raw) {

        return raw == null ? null : corrector.apply(raw);
    }

}
