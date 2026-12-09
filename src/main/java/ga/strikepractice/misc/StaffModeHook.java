package ga.strikepractice.misc;

import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class StaffModeHook {

    private static final int MIN_SAMPLE_PLAYERS = 3;

    private static final int MAX_SAMPLE_PLAYERS = 5;

    public static StaffModeHook.StaffPlugin checkVanishState(Player var0) {
        double var1 = 0.0;
        double var3 = 0.0;
        for (Player var6 : Bukkit.getOnlinePlayers()) {
            if (var1 >= 5.0) {
                break;
            }
            if (!PermissionsManager.hasPermission(var6, Permission.STAFF)) {
                var1++;
                if (!var6.canSee(var0)) {
                    var3++;
                }
            }
        }
        if (var1 < 3.0) {
            return StaffModeHook.StaffPlugin.UNKNOWN;
        }
        if (var1 > 0.0) {
            double var7 = var3 / var1;
            if (var7 > 0.6) {
                return StaffModeHook.StaffPlugin.VANISHED;
            }
            if (var7 < 0.4) {
                return StaffModeHook.StaffPlugin.VISIBLE;
            }
        }
        return StaffModeHook.StaffPlugin.UNKNOWN;
    }

    public enum StaffPlugin {
        VANISHED,
        VISIBLE,
        UNKNOWN
    }
}
