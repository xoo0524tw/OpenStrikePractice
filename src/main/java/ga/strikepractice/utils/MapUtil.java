package ga.strikepractice.utils;

import kotlin.collections.CollectionsKt;
import kotlin.collections.SetsKt;
import kotlin.internal.ProgressionUtilKt;
import kotlin.random.Random;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class MapUtil {
    public static final MapUtil.Companion Companion = new MapUtil.Companion();

    public static final Map<String, Object> mapOf(Object... arguments) {
        return Companion.mapOf(arguments);
    }

    public static final <E> Set<E> setOf(E... es) {
        return Companion.setOf((E[]) es);
    }

    public static final <T> T randomElement(Set<? extends T> ts) {
        return Companion.randomElement(ts);
    }

    public static final class Companion {
        private Companion() {}

        public final Map<String, Object> mapOf(Object... kv) {
            if (kv.length % 2 != 0) {
                String errorMessage = "mapOf requires an even number of arguments (key-value pairs), but got "
                        + kv.length + " arguments";
                throw new IllegalArgumentException(errorMessage.toString());
            }
            HashMap entries = new HashMap(kv.length / 2);
            int lastIndex = kv.length + -1;
            int index = 0;
            int progressionLastElement = ProgressionUtilKt.getProgressionLastElement(0, lastIndex, 2);
            if (index <= progressionLastElement) {
                while (true) {
                    entries.put(kv[index].toString(), kv[index + 1]);
                    if (index == progressionLastElement) {
                        break;
                    }
                    index += 2;
                }
            }
            return entries;
        }

        public final <E> Set<E> setOf(E... elements) {
            return SetsKt.hashSetOf(Arrays.copyOf(elements, elements.length));
        }

        public final <T> T randomElement(Set<? extends T> set) {
            return (T) CollectionsKt.randomOrNull(set, (Random) Random.Default);
        }
    }
}
