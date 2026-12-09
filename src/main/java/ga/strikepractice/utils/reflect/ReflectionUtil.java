package ga.strikepractice.utils.reflect;

public final class ReflectionUtil {
    public static final ReflectionUtil.Companion Companion = new ReflectionUtil.Companion();

    public static final boolean anyClassExists(String... var0) {
        return Companion.anyClassExists(var0);
    }

    public static final Class<?> getClassOrNull(String var0) {
        return Companion.getClassOrNull(var0);
    }

    public static final class Companion {
        private Companion() {}

        public final boolean anyClassExists(String... paths) {
            int var2 = 0;
            for (int var3 = paths.length; var2 < var3; var2++) {
                String var4 = paths[var2];
                if (this.getClassOrNull(var4) != null) {
                    return true;
                }
            }
            return false;
        }

        public final Class<?> getClassOrNull(String path) {
            Class var2;
            try {
                var2 = Class.forName(path);
            } catch (Exception var4) {
                var2 = null;
            }
            return var2;
        }
    }
}
