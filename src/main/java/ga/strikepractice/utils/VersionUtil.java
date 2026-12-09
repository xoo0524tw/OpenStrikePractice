package ga.strikepractice.utils;

import ga.strikepractice.utils.reflect.ReflectionUtil;

import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;

import java.util.Collection;

public final class VersionUtil {
    public static final VersionUtil.Companion Companion = new VersionUtil.Companion();
    public static final String VERSION_EXACT;
    public static final boolean IS_FOLIA;
    public static final boolean IS_PAPER;
    public static final int MAJOR;
    public static final int MINOR;
    public static final int PATCH;
    public static final String NMS = Companion.findVersion();
    public static final boolean IS_13_PLUS = Companion.isOrOver(1, 13, 0);

    public static final boolean is(int var0, int var1, int var2) {
        return Companion.is(var0, var1, var2);
    }

    public static final boolean isOver(int var0, int var1, int var2) {
        return Companion.isOver(var0, var1, var2);
    }

    public static final boolean isOrOver(int var0, int var1, int var2) {
        return Companion.isOrOver(var0, var1, var2);
    }

    public static final boolean isBelow(int var0, int var1, int var2) {
        return Companion.isBelow(var0, var1, var2);
    }

    private static final String findVersion() {
        return Companion.findVersion();
    }

    static {
        CharSequence var10000 = Bukkit.getBukkitVersion();
        Intrinsics.checkNotNullExpressionValue(var10000, "getBukkitVersion()");
        var10000 = var10000;
        String[] var0 = new String[] {"-"};
        VERSION_EXACT = (String) StringsKt.split(var10000, var0, false, 0).get(0);
        ReflectionUtil.Companion var11 = ReflectionUtil.Companion;
        var0 = new String[] {"io.papermc.paper.threadedregions.RegionizedServer"};
        IS_FOLIA = var11.anyClassExists(var0);
        ReflectionUtil.Companion var12 = ReflectionUtil.Companion;
        var0 =
                new String[] {
                    "com.destroystokyo.paper.PaperConfig",
                    "io.papermc.paper.configuration.Configuration"
                };
        IS_PAPER = var12.anyClassExists(var0);
        CharSequence var1 = VERSION_EXACT;
        Regex var2 = new Regex("\\.");
        int var3 = 0;
        Collection var7 = var2.split(var1, var3);
        boolean var8 = false;
        Collection var9 = var7;
        var0 = (String[]) var9.toArray(new String[0]);
        MAJOR = Integer.parseInt(var0[0]);
        MINOR = Integer.parseInt(var0[1]);
        PATCH = var0.length > 2 ? Integer.parseInt(var0[2]) : 0;
    }

    public static final class Companion {
        private Companion() {}

        public final boolean is(int var1, int var2, int var3) {
            return VersionUtil.MAJOR == var1
                    && VersionUtil.MINOR == var2
                    && VersionUtil.PATCH == var3;
        }

        public final boolean isOver(int var1, int var2, int var3) {
            return VersionUtil.MAJOR > var1
                    ? true
                    : (VersionUtil.MAJOR == var1 && VersionUtil.MINOR > var2
                            ? true
                            : (VersionUtil.MAJOR == var1 && VersionUtil.MINOR == var2
                                    ? VersionUtil.PATCH > var3
                                    : false));
        }

        public final boolean isOrOver(int var1, int var2, int var3) {
            return this.isOver(var1, var2, var3)
                    || VersionUtil.MAJOR == var1
                            && VersionUtil.MINOR == var2
                            && VersionUtil.PATCH == var3;
        }

        public final boolean isBelow(int var1, int var2, int var3) {
            return VersionUtil.MAJOR < var1
                    ? true
                    : (VersionUtil.MAJOR == var1 && VersionUtil.MINOR < var2
                            ? true
                            : (VersionUtil.MAJOR == var1 && VersionUtil.MINOR == var2
                                    ? VersionUtil.PATCH < var3
                                    : false));
        }

        private final String findVersion() {
            if (VersionUtil.IS_PAPER && (VersionUtil.MAJOR > 1 || VersionUtil.MINOR >= 20)) {
                switch (VersionUtil.VERSION_EXACT) {
                    case "1.20":
                    case "1.20.1":
                        return "1_20_R1";
                    case "1.21":
                    case "1.21.1":
                        return "1_21_R1";
                    case "1.20.2":
                    case "1.20.3":
                        return "1_20_R2";
                    case "1.20.4":
                        return "1_20_R3";
                    case "1.20.5":
                    case "1.20.6":
                        return "1_20_R4";
                }
                return "UNKNOWN";
            } else {
                String var10000 = Bukkit.getServer().getClass().getPackage().getName();
                String var1 = var10000;
                int var2 = 24;
                var10000 = var1.substring(var2);
                return var10000;
            }
        }
    }
}
