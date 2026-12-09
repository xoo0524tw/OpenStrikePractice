package ga.strikepractice.protection;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.weather.WeatherChangeEvent;

public class AntiRainListener implements Listener {
    public AntiRainListener() {
        for (World var2 : Bukkit.getWorlds()) {
            var2.setStorm(false);
            var2.setThundering(false);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent var1) {
        var1.setCancelled(true);
    }
}
