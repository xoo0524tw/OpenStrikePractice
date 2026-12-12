package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class PlayerStatsSaver extends BukkitRunnable {
    private final StrikePractice plugin;

    public PlayerStatsSaver(StrikePractice plugin) {
        this.plugin = plugin;
        int playerStatsAutoSavePeriod = StrikePractice.getInstance().getConfiguration()
                .getInt("player-stats-auto-save-period") * 20;
        if (playerStatsAutoSavePeriod < 60) {
            Bukkit.getLogger().warning("player-stats-auto-save-period was set to " + playerStatsAutoSavePeriod
                    + " seconds. Increasing the period to avoid problems and lag.");
            playerStatsAutoSavePeriod = 60;
        }
        this.runTaskTimerAsynchronously(plugin, 200L, playerStatsAutoSavePeriod);
    }

    public void run() {
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(onlinePlayer.getUniqueId(), false);
            if (stats != null && stats.shouldSave()) {
                stats.save();
            }
        }
    }
}
