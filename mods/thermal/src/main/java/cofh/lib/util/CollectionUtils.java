package cofh.lib.util;

import java.util.function.ToIntFunction;

/**
 * Small collection helpers that upstream took from covers1624's Quack library.
 */
public final class CollectionUtils {

    private CollectionUtils() {

    }

    public static <T> T maxBy(Iterable<T> iterable, ToIntFunction<T> func) {

        T max = null;
        int maxValue = 0;
        for (T t : iterable) {
            int value = func.applyAsInt(t);
            if (max == null || value > maxValue) {
                max = t;
                maxValue = value;
            }
        }
        return max;
    }

    @SuppressWarnings ("unchecked")
    public static <T> T unsafeCast(Object object) {

        return (T) object;
    }

}
