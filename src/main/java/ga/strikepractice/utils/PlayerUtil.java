package ga.strikepractice.utils;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlayerUtil {
    public static Player getPlayer(String var0) {
        if (var0 != null && var0.length() != 0 && !var0.equals(" ")) {
            for (Player var2 : Bukkit.getOnlinePlayers()) {
                if (var2.getName().equals(var0)) {
                    return var2;
                }
            }
            return Bukkit.getPlayer(var0);
        } else {
            return null;
        }
    }
}
