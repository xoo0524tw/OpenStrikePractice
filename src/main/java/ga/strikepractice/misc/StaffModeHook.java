package ga.strikepractice.misc;

import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class StaffModeHook {
    private static final int MIN_SAMPLE_PLAYERS = 3;
    private static final int MAX_SAMPLE_PLAYERS = 5;

    public static StaffModeHook.StaffPlugin checkVanishState(Player player) {
        double examined = 0.0;
        double vanished = 0.0;
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (examined >= 5.0) {
                break;
            }
            if (!PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                examined++;
                if (!onlinePlayer.canSee(player)) {
                    vanished++;
                }
            }
        }
        if (examined < 3.0) {
            return StaffModeHook.StaffPlugin.UNKNOWN;
        }
        if (examined > 0.0) {
            double ratio = vanished / examined;
            if (ratio > 0.6) {
                return StaffModeHook.StaffPlugin.INVISIBLE;
            }
            if (ratio < 0.4) {
                return StaffModeHook.StaffPlugin.VISIBLE;
            }
        }
        return StaffModeHook.StaffPlugin.UNKNOWN;
    }

    public enum StaffPlugin {
        INVISIBLE,
        VISIBLE,
        UNKNOWN;

        // Keep field references from plugins compiled against earlier builds.
        @Deprecated
        public static final StaffPlugin VANISHED = INVISIBLE;
    }
}
