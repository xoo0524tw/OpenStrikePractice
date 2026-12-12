package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.stats.DefaultPlayerStats;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class MatchLimitRunnable extends BukkitRunnable {
    private final boolean unrankedLimit;
    private final boolean rankedLimit;

    public MatchLimitRunnable(StrikePractice plugin, boolean unrankedLimit, boolean rankedLimit) {
        this.unrankedLimit = unrankedLimit;
        this.rankedLimit = rankedLimit;
        this.runTaskTimerAsynchronously(plugin, 1200L, 18000L);
    }

    public void run() {
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(onlinePlayer.getUniqueId(), true, false);
            stats.checkMatchLimitUpdate(this.unrankedLimit, this.rankedLimit);
        }
    }
}
