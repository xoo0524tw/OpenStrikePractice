package ga.strikepractice.utils;

import kotlin.random.Random;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class MapUtil {
    public static final MapUtil.Companion Companion = new MapUtil.Companion();

    public static final Map<String, Object> mapOf(Object... arguments) {
        return Companion.mapOf(arguments);
    }

    public static final <E> Set<E> setOf(E... es) {
        return Companion.setOf(es);
    }

    public static final <T> T randomElement(Set<? extends T> ts) {
        return Companion.randomElement(ts);
    }

    public static final class Companion {
        private Companion() {}

        public final Map<String, Object> mapOf(Object... kv) {
            checkNotNullParameter(kv, "kv");
            if (kv.length % 2 != 0) {
                String errorMessage = "mapOf requires an even number of arguments (key-value pairs), but got "
                        + kv.length + " arguments";
                throw new IllegalArgumentException(errorMessage.toString());
            }
            Map<String, Object> entries = new HashMap<>(kv.length / 2);
            for (int index = 0; index < kv.length; index += 2) {
                entries.put(kv[index].toString(), kv[index + 1]);
            }
            return entries;
        }

        public final <E> Set<E> setOf(E... elements) {
            checkNotNullParameter(elements, "elements");
            int size = elements.length;
            int capacity = size < 3 ? size + 1 : size < (1 << 30) ? (int) (size / 0.75f + 1) : Integer.MAX_VALUE;
            Set<E> result = new HashSet<>(capacity);
            Collections.addAll(result, elements);
            return result;
        }

        public final <T> T randomElement(Set<? extends T> set) {
            checkNotNullParameter(set, "set");
            if (set.isEmpty()) {
                return null;
            }
            int index = Random.Default.nextInt(set.size());
            int position = 0;
            for (T element : set) {
                if (position++ == index) {
                    return element;
                }
            }
            throw new IndexOutOfBoundsException("Collection doesn't contain element at index " + index + ".");
        }
    }
}
