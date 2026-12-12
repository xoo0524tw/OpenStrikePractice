package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;

import java.util.concurrent.CompletableFuture;

public final class Scheduler {
    public static void runAsync(Runnable runnable) {
        CompletableFuture.runAsync(runnable);
    }

    public static void execute(boolean async, Runnable runnable) {
        if (async) {
            runAsync(runnable);
        } else {
            runnable.run();
        }
    }

    public static void runSync(Runnable runnable) {
        Bukkit.getScheduler().runTask(StrikePractice.getInstance(), runnable);
    }

    public static void runLater(Runnable runnable, long delay) {
        Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(), runnable, delay);
    }

    public static void runTaskTimer(Runnable runnable, long delay, long period) {
        Bukkit.getScheduler().runTaskTimer(StrikePractice.getInstance(), runnable, delay, period);
    }

    public static void runTaskLaterAsynchronously(Runnable runnable, long delay) {
        Bukkit.getScheduler().runTaskLaterAsynchronously(StrikePractice.getInstance(), runnable, delay);
    }

    public static void runTaskTimerAsynchronously(Runnable runnable, long delay, long period) {
        Bukkit.getScheduler().runTaskTimerAsynchronously(StrikePractice.getInstance(), runnable, delay, period);
    }

    public static void ensureMainThread(Runnable runnable) {
        if (Bukkit.isPrimaryThread()) {
            runnable.run();
        } else {
            runSync(runnable);
        }
    }
}
