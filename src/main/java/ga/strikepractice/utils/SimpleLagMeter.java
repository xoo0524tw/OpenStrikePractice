package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import org.bukkit.scheduler.BukkitRunnable;

public class SimpleLagMeter extends BukkitRunnable {
    private static long lastTickTime;
    private static long lastTickDuration;

    public SimpleLagMeter() {
        this.runTaskTimer(StrikePractice.getInstance(), 20L, StrikePractice.performanceMode ? 100L : 20L);
        lastTickTime = System.currentTimeMillis();
    }

    public void run() {
        lastTickDuration = System.currentTimeMillis() - lastTickTime;
        lastTickTime = System.currentTimeMillis();
    }

    public static long getDelay() {
        if (StrikePractice.performanceMode) {
            long delay = lastTickDuration / 5L;
            return Math.max(0L, delay);
        }
        return lastTickDuration;
    }
}
