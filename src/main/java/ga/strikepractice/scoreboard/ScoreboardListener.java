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
        this.teleportUpdate = StrikePractice.getInstance().getFileManager()
                .getScoreboardConfig().getBoolean("scoreboard.teleport-update");
    }

    public static boolean tooEarly(Player player) {
        return tooEarly(player.getUniqueId());
    }

    public static boolean tooEarly(UUID playerId) {
        if (joinTimestamps.containsKey(playerId)) {
            if (joinTimestamps.get(playerId) + 550L > System.currentTimeMillis()) {
                return true;
            }
            joinTimestamps.remove(playerId);
        }
        return false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        ScoreboardManager.getScoreboardManager().onTeleport(event);
        if (!(this.teleportUpdate && Bukkit.getPlayer(event.getPlayer().getUniqueId()) != null
                && !tooEarly(event.getPlayer()))) {
            return;
        }

        if (event.getFrom().getWorld() != event.getTo().getWorld()
                || event.getFrom().distanceSquared(event.getTo()) > 2500.0) {
            ScoreboardUpdater.addToQueue(event.getPlayer(), 2);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        joinTimestamps.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
        ScoreboardUpdater.addToQueue(event.getPlayer(), 12);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Map<UUID, Board> scoreboardManager = ScoreboardManager.getScoreboardManager().getBoards();
        UUID playerId = event.getPlayer().getUniqueId();
        Board board = scoreboardManager.get(playerId);
        if (board == null) {
            return;
        }

        scoreboardManager.remove(playerId);
        if (board.getScoreboard() != null) {
            for (Team team : board.getScoreboard().getTeams()) {
                team.unregister();
            }
        }
    }
}
