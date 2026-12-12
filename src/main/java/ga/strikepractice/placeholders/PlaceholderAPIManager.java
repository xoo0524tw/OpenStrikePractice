package ga.strikepractice.placeholders;

import ga.strikepractice.StrikePractice;

import me.clip.placeholderapi.PlaceholderAPI;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlaceholderAPIManager {
    private static PlaceholderAPIManager manager;
    private boolean enabled;

    public PlaceholderAPIManager(StrikePractice plugin) {
        manager = this;
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PlaceholderAPIHook(plugin).register();
            this.enabled = true;
        }
    }

    public String handlePlaceHolders(Player player, String text) {
        return this.enabled && text != null ? PlaceholderAPI.setPlaceholders(player, text) : text;
    }

    public static PlaceholderAPIManager getManager() {
        return manager != null ? manager : (manager = new PlaceholderAPIManager(StrikePractice.getInstance()));
    }
}
