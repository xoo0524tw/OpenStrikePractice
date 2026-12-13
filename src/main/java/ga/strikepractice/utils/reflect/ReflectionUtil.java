package ga.strikepractice.utils.reflect;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class ReflectionUtil {
    public static final ReflectionUtil.Companion Companion = new ReflectionUtil.Companion();

    public static final boolean anyClassExists(String... classNames) {
        return Companion.anyClassExists(classNames);
    }

    public static final Class<?> getClassOrNull(String className) {
        return Companion.getClassOrNull(className);
    }

    public static final class Companion {
        private Companion() {}

        public final boolean anyClassExists(String... paths) {
            checkNotNullParameter(paths, "paths");
            int index = 0;
            for (int i = paths.length; index < i; index++) {
                String className = paths[index];
                if (this.getClassOrNull(className) != null) {
                    return true;
                }
            }
            return false;
        }

        public final Class<?> getClassOrNull(String path) {
            checkNotNullParameter(path, "path");
            Class<?> type;
            try {
                type = Class.forName(path);
            } catch (Exception ignored) {
                type = null;
            }
            return type;
        }
    }
}
