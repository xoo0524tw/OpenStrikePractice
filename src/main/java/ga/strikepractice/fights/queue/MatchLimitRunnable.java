package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.stats.DefaultPlayerStats;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class MatchLimitRunnable extends BukkitRunnable {

    private final boolean unrankedLimit;

    private final boolean rankedLimit;

    public MatchLimitRunnable(StrikePractice var1, boolean var2, boolean var3) {
        this.unrankedLimit = var2;
        this.rankedLimit = var3;
        this.runTaskTimerAsynchronously(var1, 1200L, 18000L);
    }

    public void run() {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            DefaultPlayerStats var3 = DefaultPlayerStats.getStats(var2.getUniqueId(), true, false);
            var3.checkMatchLimitUpdate(this.unrankedLimit, this.rankedLimit);
        }
    }
}
