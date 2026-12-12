package ga.strikepractice.utils;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlayerUtil {
    public static Player getPlayer(String name) {
        if (!(name != null && name.length() != 0 && !name.equals(" "))) {
            return null;
        }

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.getName().equals(name)) {
                return onlinePlayer;
            }
        }
        return Bukkit.getPlayer(name);
    }
}
