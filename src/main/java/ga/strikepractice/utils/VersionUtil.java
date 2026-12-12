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

    public static final boolean is(int major, int minor, int patch) {
        return Companion.is(major, minor, patch);
    }

    public static final boolean isOver(int major, int minor, int patch) {
        return Companion.isOver(major, minor, patch);
    }

    public static final boolean isOrOver(int major, int minor, int patch) {
        return Companion.isOrOver(major, minor, patch);
    }

    public static final boolean isBelow(int major, int minor, int patch) {
        return Companion.isBelow(major, minor, patch);
    }

    private static final String findVersion() {
        return Companion.findVersion();
    }

    static {
        CharSequence charSequence = Bukkit.getBukkitVersion();
        Intrinsics.checkNotNullExpressionValue(charSequence, "getBukkitVersion()");
        charSequence = charSequence;
        String[] parts = new String[] {"-"};
        VERSION_EXACT = (String) StringsKt.split(charSequence, parts, false, 0).get(0);
        ReflectionUtil.Companion companion = ReflectionUtil.Companion;
        parts = new String[] {"io.papermc.paper.threadedregions.RegionizedServer"};
        IS_FOLIA = companion.anyClassExists(parts);
        ReflectionUtil.Companion reflection = ReflectionUtil.Companion;
        parts = new String[] {
            "com.destroystokyo.paper.PaperConfig", "io.papermc.paper.configuration.Configuration"
        };
        IS_PAPER = reflection.anyClassExists(parts);
        CharSequence versionString = VERSION_EXACT;
        Regex regex = new Regex("\\.");
        int splitLimit = 0;
        Collection elements = regex.split(versionString, splitLimit);
        boolean unusedFlag = false;
        Collection versionFields = elements;
        parts = (String[]) versionFields.toArray(new String[0]);
        MAJOR = Integer.parseInt(parts[0]);
        MINOR = Integer.parseInt(parts[1]);
        PATCH = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
    }

    public static final class Companion {
        private Companion() {}

        public final boolean is(int major, int minor, int patch) {
            return VersionUtil.MAJOR == major && VersionUtil.MINOR == minor && VersionUtil.PATCH == patch;
        }

        public final boolean isOver(int major, int minor, int patch) {
            return VersionUtil.MAJOR > major ? true : (VersionUtil.MAJOR == major && VersionUtil.MINOR > minor
                    ? true : (VersionUtil.MAJOR == major && VersionUtil.MINOR == minor
                    ? VersionUtil.PATCH > patch : false));
        }

        public final boolean isOrOver(int major, int minor, int patch) {
            return this.isOver(major, minor, patch) || VersionUtil.MAJOR == major
                    && VersionUtil.MINOR == minor && VersionUtil.PATCH == patch;
        }

        public final boolean isBelow(int major, int minor, int patch) {
            return VersionUtil.MAJOR < major ? true : (VersionUtil.MAJOR == major && VersionUtil.MINOR < minor
                    ? true : (VersionUtil.MAJOR == major && VersionUtil.MINOR == minor
                    ? VersionUtil.PATCH < patch : false));
        }

        private final String findVersion() {
            if (!(VersionUtil.IS_PAPER && (VersionUtil.MAJOR > 1 || VersionUtil.MINOR >= 20))) {
                String name = Bukkit.getServer().getClass().getPackage().getName();
                String version = name;
                int startIndex = 24;
                name = version.substring(startIndex);
                return name;
            }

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
        }
    }
}
