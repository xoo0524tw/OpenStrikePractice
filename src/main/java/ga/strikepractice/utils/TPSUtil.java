package ga.strikepractice.utils;

import org.bukkit.Bukkit;
import org.bukkit.Server;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;

public final class TPSUtil {
    private static WeakReference<?> serverConsoleRef;
    private static Field recentTps;

    public static double get1MinTPS() {
        return getRecentTPS()[0];
    }

    public static double get1MinTPSRounded() {
        return round(getRecentTPS()[0], 1);
    }

    public static double get1MinTPSRounded(int var0) {
        return round(getRecentTPS()[0], var0);
    }

    public static double[] getRecentTPS() {
        try {
            if (serverConsoleRef == null || serverConsoleRef.get() == null) {
                Server var0 = Bukkit.getServer();
                Field var1 = var0.getClass().getDeclaredField("console");
                var1.setAccessible(true);
                serverConsoleRef = new WeakReference<>(var1.get(var0));
            }
            if (recentTps == null) {
                recentTps =
                        serverConsoleRef
                                .get()
                                .getClass()
                                .getSuperclass()
                                .getDeclaredField("recentTps");
                recentTps.setAccessible(true);
            }
            return (double[]) recentTps.get(serverConsoleRef.get());
        } catch (IllegalAccessException | NoSuchFieldException var2) {
            return new double[] {20.0, 20.0, 20.0};
        }
    }

    public static double round(double var0, int var2) {
        if (var2 < 0) {
            throw new IllegalArgumentException();
        } else {
            return Math.round(var0 * Math.pow(10.0, var2)) / Math.pow(10.0, var2);
        }
    }
}
