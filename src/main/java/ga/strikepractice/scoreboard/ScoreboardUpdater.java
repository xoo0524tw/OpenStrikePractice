package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.placeholders.PlaceholderMode;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ScoreboardUpdater extends BukkitRunnable {

    private static long delay;

    private static long lobbyDelay;

    public static boolean separateLobbyDelay;

    private static final Map<UUID, Integer> updateQueue = new ConcurrentHashMap<>();

    public static BukkitTask task;

    public static boolean syncSet;

    private final StrikePractice plugin;

    public ScoreboardUpdater(StrikePractice var1) {
        this.plugin = var1;
        YamlConfiguration var2 = var1.getFileManager().getScoreboardConfig();
        delay = var2.getLong("scoreboard.update-time");
        lobbyDelay = var2.getLong("scoreboard.lobby-update-time");
        syncSet = var2.getBoolean("scoreboard.sync-set");
        Bukkit.getLogger()
                .info(
                        String.format(
                                "Scoreboard delay: %s, lobby: %s, syncSet: %s",
                                delay, lobbyDelay, syncSet));
        if (delay <= 0L) {
            delay = 1L;
        }
        if (lobbyDelay != delay) {
            separateLobbyDelay = true;
        }
        task = this.runTaskTimerAsynchronously(var1, 1L, 1L);
        int var3 = (int) delay;
        for (Player var5 : Bukkit.getOnlinePlayers()) {
            addToQueue(var5, var3++);
        }
        if (lobbyDelay < 20L) {
            Bukkit.getLogger()
                    .warning("It's highly recommended to keep scoreboard.lobby-update-time at 20!");
        }
        if (delay < 20L) {
            Bukkit.getLogger()
                    .warning("It's highly recommended to keep scoreboard.update-time at 20!");
        }
    }

    public static long getDelay() {
        return delay;
    }

    public static void addUpdateNextTick(UUID var0) {
        updateQueue.put(var0, 1);
    }

    public static void addToQueue(Player var0, int var1) {
        updateQueue.put(var0.getUniqueId(), var1);
    }

    public void run() {
        this.tickQueue();
        if (this.plugin.getTagManager().hasPendingJobs()) {
            if (syncSet) {
                if (!StrikePractice.disabling) {
                    Scheduler.runSync(() -> this.plugin.getTagManager().processTagJobs());
                }
            } else {
                this.plugin.getTagManager().processTagJobs();
            }
        }
    }

    private void tickQueue() {
        Iterator var1 = updateQueue.entrySet().iterator();
        while (var1.hasNext()) {
            Entry var2 = (Entry) var1.next();
            int var3 = (Integer) var2.getValue();
            if (--var3 <= 0) {
                Player var4 = Bukkit.getPlayer((UUID) var2.getKey());
                if (var4 == null) {
                    var1.remove();
                    continue;
                }
                if (ScoreboardManager.getScoreboardManager().updateScoreboard(var4)
                                == PlaceholderMode.DEFAULT
                        && !(AbstractFight.getCurrentFight(var4) instanceof FFAFight)) {
                    var3 = (int) lobbyDelay;
                } else {
                    var3 = (int) delay;
                }
            }
            updateQueue.put((UUID) var2.getKey(), var3);
        }
    }
}
