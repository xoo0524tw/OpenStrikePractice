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

    public ScoreboardUpdater(StrikePractice plugin) {
        this.plugin = plugin;
        YamlConfiguration config = plugin.getFileManager().getScoreboardConfig();
        delay = config.getLong("scoreboard.update-time");
        lobbyDelay = config.getLong("scoreboard.lobby-update-time");
        syncSet = config.getBoolean("scoreboard.sync-set");
        Bukkit.getLogger().info(String.format("Scoreboard delay: %s, lobby: %s, syncSet: %s",
                delay, lobbyDelay, syncSet));
        if (delay <= 0L) {
            delay = 1L;
        }
        if (lobbyDelay != delay) {
            separateLobbyDelay = true;
        }
        task = this.runTaskTimerAsynchronously(plugin, 1L, 1L);
        int count = (int) delay;
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            addToQueue(onlinePlayer, count++);
        }
        if (lobbyDelay < 20L) {
            Bukkit.getLogger().warning("It's highly recommended to keep scoreboard.lobby-update-time at 20!");
        }
        if (delay < 20L) {
            Bukkit.getLogger().warning("It's highly recommended to keep scoreboard.update-time at 20!");
        }
    }

    public static long getDelay() {
        return delay;
    }

    public static void addUpdateNextTick(UUID playerId) {
        updateQueue.put(playerId, 1);
    }

    public static void addToQueue(Player player, int delay) {
        updateQueue.put(player.getUniqueId(), delay);
    }

    public void run() {
        this.tickQueue();
        if (!this.plugin.getTagManager().hasPendingJobs()) {
            return;
        }

        if (syncSet) {
            if (!StrikePractice.disabling) {
                Scheduler.runSync(() -> this.plugin.getTagManager().processTagJobs());
            }
        } else {
            this.plugin.getTagManager().processTagJobs();
        }
    }

    private void tickQueue() {
        Iterator<Entry<UUID, Integer>> queuedUpdateIterator = updateQueue.entrySet().iterator();
        while (queuedUpdateIterator.hasNext()) {
            Entry<UUID, Integer> entry = queuedUpdateIterator.next();
            int entryValue = entry.getValue();
            if (--entryValue <= 0) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player == null) {
                    queuedUpdateIterator.remove();
                    continue;
                }
                if (ScoreboardManager.getScoreboardManager().updateScoreboard(player) == PlaceholderMode.DEFAULT
                        && !(AbstractFight.getCurrentFight(player) instanceof FFAFight)) {
                    entryValue = (int) lobbyDelay;
                } else {
                    entryValue = (int) delay;
                }
            }
            updateQueue.put(entry.getKey(), entryValue);
        }
    }
}
