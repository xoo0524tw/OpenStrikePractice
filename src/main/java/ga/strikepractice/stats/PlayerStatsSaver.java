package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class PlayerStatsSaver extends BukkitRunnable {
    private final StrikePractice plugin;

    public PlayerStatsSaver(StrikePractice var1) {
        this.plugin = var1;
        int var2 =
                StrikePractice.getInstance()
                                .getConfiguration()
                                .getInt("player-stats-auto-save-period")
                        * 20;
        if (var2 < 60) {
            Bukkit.getLogger()
                    .warning(
                            "player-stats-auto-save-period was set to "
                                    + var2
                                    + " seconds. Increasing the period to avoid problems and lag.");
            var2 = 60;
        }
        this.runTaskTimerAsynchronously(var1, 200L, var2);
    }

    public void run() {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            DefaultPlayerStats var3 = DefaultPlayerStats.getStats(var2.getUniqueId(), false);
            if (var3 != null && var3.shouldSave()) {
                var3.save();
            }
        }
    }
}
