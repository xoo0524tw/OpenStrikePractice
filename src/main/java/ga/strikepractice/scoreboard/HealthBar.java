package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class HealthBar {
    private static final String OBJECTIVE_NAME = "health_dummy";
    private static final String HEART_DISPLAY_NAME = ChatColor.RED + "❤";

    private static final Queue<UUID> updateQueue = new ConcurrentLinkedQueue<>();

    private static final Map<UUID, Integer> lastHealthValues = new ConcurrentHashMap<>();

    public static void setupHealthBar(Player player) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective("health_dummy");
        if (objective != null) {
            objective.unregister();
        }
        Objective healthObjective = scoreboard.registerNewObjective("health_dummy", "dummy");
        healthObjective.setDisplayName(HEART_DISPLAY_NAME);
        healthObjective.setDisplaySlot(DisplaySlot.BELOW_NAME);
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null) {
            for (Player currentPlayer : fight.getPlayersInFight()) {
                if (currentPlayer != null && currentPlayer.isOnline()) {
                    updatePlayerHealthFor(player, currentPlayer);
                }
            }
        } else {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer != null && onlinePlayer.isOnline()) {
                    updatePlayerHealthFor(player, onlinePlayer);
                }
            }
        }
    }

    public static void removeHealthBar(Player player) {
        Objective objective = player.getScoreboard().getObjective("health_dummy");
        if (objective != null) {
            objective.unregister();
        }
        UUID playerId = player.getUniqueId();
        updateQueue.remove(playerId);
        lastHealthValues.remove(playerId);
    }

    public static void queueHealthUpdate(Player player) {
        if (!(player != null && player.isOnline())) {
            return;
        }

        UUID playerId = player.getUniqueId();
        if (!updateQueue.contains(playerId)) {
            updateQueue.offer(playerId);
        }
    }

    private static void startUpdateTask() {
        StrikePractice plugin = StrikePractice.getInstance();
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!updateQueue.isEmpty()) {
                UUID playerId;
                while ((playerId = updateQueue.poll()) != null) {
                    Player player = Bukkit.getPlayer(playerId);
                    if (player != null && player.isOnline()) {
                        int health = (int) Math.ceil(player.getHealth());
                        if (!lastHealthValues.containsKey(playerId) || lastHealthValues.get(playerId) != health) {
                            lastHealthValues.put(playerId, health);
                            Fight fight = AbstractFight.getCurrentFight(player);
                            if (fight != null) {
                                for (Player currentPlayer : fight.getPlayersInFight()) {
                                    if (currentPlayer != null && currentPlayer.isOnline()) {
                                        setHealthScore(currentPlayer, player, health);
                                    }
                                }
                            } else {
                                SPDebugger.debug("Player " + player.getName()
                                        + "'s fight was not found, updating health for all online players.");
                                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                                    if (onlinePlayer != null && onlinePlayer.isOnline()) {
                                        setHealthScore(onlinePlayer, player, health);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        20L, 10L);
    }

    private static void updatePlayerHealthFor(Player viewer, Player target) {
        if (target != null && target.isOnline()) {
            setHealthScore(viewer, target, (int) Math.ceil(target.getHealth()));
        }
    }

    private static void setHealthScore(Player viewer, Player target, int health) {
        if (!(viewer != null && viewer.isOnline() && target != null)) {
            return;
        }

        Scoreboard scoreboard = viewer.getScoreboard();
        Objective objective = scoreboard.getObjective("health_dummy");
        if (objective == null) {
            return;
        }

        try {
            objective.getScore(target.getName()).setScore(health);
        } catch (IllegalStateException illegalStateException) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("Error updating health bar for " + target.getName()
                        + " on " + viewer.getName() + "'s scoreboard");
            }
            if (SPDebugger.getTRACE()) {
                illegalStateException.printStackTrace();
            }
        }
    }

    static {
        startUpdateTask();
    }
}
