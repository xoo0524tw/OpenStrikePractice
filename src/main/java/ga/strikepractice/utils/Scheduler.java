package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;

import java.util.concurrent.CompletableFuture;

public final class Scheduler {
    public static void runAsync(Runnable var0) {
        CompletableFuture.runAsync(var0);
    }

    public static void execute(boolean var0, Runnable var1) {
        if (var0) {
            runAsync(var1);
        } else {
            var1.run();
        }
    }

    public static void runSync(Runnable var0) {
        Bukkit.getScheduler().runTask(StrikePractice.getInstance(), var0);
    }

    public static void runLater(Runnable var0, long var1) {
        Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(), var0, var1);
    }

    public static void runTaskTimer(Runnable var0, long var1, long var3) {
        Bukkit.getScheduler().runTaskTimer(StrikePractice.getInstance(), var0, var1, var3);
    }

    public static void runTaskLaterAsynchronously(Runnable var0, long var1) {
        Bukkit.getScheduler().runTaskLaterAsynchronously(StrikePractice.getInstance(), var0, var1);
    }

    public static void runTaskTimerAsynchronously(Runnable var0, long var1, long var3) {
        Bukkit.getScheduler()
                .runTaskTimerAsynchronously(StrikePractice.getInstance(), var0, var1, var3);
    }

    public static void ensureMainThread(Runnable var0) {
        if (Bukkit.isPrimaryThread()) {
            var0.run();
        } else {
            runSync(var0);
        }
    }
}
