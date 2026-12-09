package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scoreboard.Team;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ScoreboardListener implements Listener {

    private static final Map<UUID, Long> joinTimestamps = new ConcurrentHashMap<>();

    private static final int INITIAL_UPDATE_DELAY = 12;

    private boolean teleportUpdate;

    public ScoreboardListener() {
        this.reloadConfig();
    }

    public void reloadConfig() {
        this.teleportUpdate =
                StrikePractice.getInstance()
                        .getFileManager()
                        .getScoreboardConfig()
                        .getBoolean("scoreboard.teleport-update");
    }

    public static boolean tooEarly(Player var0) {
        return tooEarly(var0.getUniqueId());
    }

    public static boolean tooEarly(UUID var0) {
        if (joinTimestamps.containsKey(var0)) {
            if (joinTimestamps.get(var0) + 550L > System.currentTimeMillis()) {
                return true;
            }
            joinTimestamps.remove(var0);
        }
        return false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent var1) {
        ScoreboardManager.getScoreboardManager().onTeleport(var1);
        if (this.teleportUpdate
                && Bukkit.getPlayer(var1.getPlayer().getUniqueId()) != null
                && !tooEarly(var1.getPlayer())) {
            if (var1.getFrom().getWorld() != var1.getTo().getWorld()
                    || var1.getFrom().distanceSquared(var1.getTo()) > 2500.0) {
                ScoreboardUpdater.addToQueue(var1.getPlayer(), 2);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent var1) {
        joinTimestamps.put(var1.getPlayer().getUniqueId(), System.currentTimeMillis());
        ScoreboardUpdater.addToQueue(var1.getPlayer(), 12);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        Map var2 = ScoreboardManager.getScoreboardManager().getBoards();
        UUID var3 = var1.getPlayer().getUniqueId();
        Board var4 = (Board) var2.get(var3);
        if (var4 != null) {
            var2.remove(var3);
            if (var4.getScoreboard() != null) {
                for (Team var6 : var4.getScoreboard().getTeams()) {
                    var6.unregister();
                }
            }
        }
    }
}
