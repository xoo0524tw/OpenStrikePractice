package ga.strikepractice.placeholders;

import ga.strikepractice.StrikePractice;

import me.clip.placeholderapi.PlaceholderAPI;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlaceholderAPIManager {

    private static PlaceholderAPIManager manager;

    private boolean enabled;

    public PlaceholderAPIManager(StrikePractice var1) {
        manager = this;
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PlaceholderAPIHook(var1).register();
            this.enabled = true;
        }
    }

    public String handlePlaceHolders(Player var1, String var2) {
        return this.enabled && var2 != null ? PlaceholderAPI.setPlaceholders(var1, var2) : var2;
    }

    public static PlaceholderAPIManager getManager() {
        return manager != null
                ? manager
                : (manager = new PlaceholderAPIManager(StrikePractice.getInstance()));
    }
}
