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

    public static double get1MinTPSRounded(int precision) {
        return round(getRecentTPS()[0], precision);
    }

    public static double[] getRecentTPS() {
        try {
            if (serverConsoleRef == null || serverConsoleRef.get() == null) {
                Server server = Bukkit.getServer();
                Field field = server.getClass().getDeclaredField("console");
                field.setAccessible(true);
                serverConsoleRef = new WeakReference<>(field.get(server));
            }
            if (recentTps == null) {
                recentTps = serverConsoleRef.get().getClass().getSuperclass().getDeclaredField("recentTps");
                recentTps.setAccessible(true);
            }
            return (double[]) recentTps.get(serverConsoleRef.get());
        } catch (IllegalAccessException | NoSuchFieldException ignored) {
            return new double[] {20.0, 20.0, 20.0};
        }
    }

    public static double round(double number, int precision) {
        if (precision < 0) {
            throw new IllegalArgumentException();
        }
        return Math.round(number * Math.pow(10.0, precision)) / Math.pow(10.0, precision);
    }
}
