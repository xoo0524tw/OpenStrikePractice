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

    public static final Map<String, Object> mapOf(Object... var0) {
        return Companion.mapOf(var0);
    }

    public static final <E> Set<E> setOf(E... var0) {
        return Companion.setOf((E[]) var0);
    }

    public static final <T> T randomElement(Set<? extends T> var0) {
        return Companion.randomElement(var0);
    }

    public static final class Companion {
        private Companion() {}

        public final Map<String, Object> mapOf(Object... kv) {
            if (kv.length % 2 != 0) {
                String var7 =
                        "mapOf requires an even number of arguments (key-value pairs), but got "
                                + kv.length
                                + " arguments";
                throw new IllegalArgumentException(var7.toString());
            }
            HashMap var2 = new HashMap(kv.length / 2);
            int var3 = kv.length + -1;
            int var4 = 0;
            int var5 = ProgressionUtilKt.getProgressionLastElement(0, var3, 2);
            if (var4 <= var5) {
                while (true) {
                    var2.put(kv[var4].toString(), kv[var4 + 1]);
                    if (var4 == var5) {
                        break;
                    }
                    var4 += 2;
                }
            }
            return var2;
        }

        public final <E> Set<E> setOf(E... elements) {
            return SetsKt.hashSetOf(Arrays.copyOf(elements, elements.length));
        }

        public final <T> T randomElement(Set<? extends T> set) {
            return (T) CollectionsKt.randomOrNull(set, (Random) Random.Default);
        }
    }
}
