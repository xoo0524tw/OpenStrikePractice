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

    public static void setupHealthBar(Player var0) {
        Scoreboard var1 = var0.getScoreboard();
        Objective var2 = var1.getObjective("health_dummy");
        if (var2 != null) {
            var2.unregister();
        }
        Objective var3 = var1.registerNewObjective("health_dummy", "dummy");
        var3.setDisplayName(HEART_DISPLAY_NAME);
        var3.setDisplaySlot(DisplaySlot.BELOW_NAME);
        Fight var4 = AbstractFight.getCurrentFight(var0);
        if (var4 != null) {
            for (Player var6 : var4.getPlayersInFight()) {
                if (var6 != null && var6.isOnline()) {
                    updatePlayerHealthFor(var0, var6);
                }
            }
        } else {
            for (Player var8 : Bukkit.getOnlinePlayers()) {
                if (var8 != null && var8.isOnline()) {
                    updatePlayerHealthFor(var0, var8);
                }
            }
        }
    }

    public static void removeHealthBar(Player var0) {
        Objective var1 = var0.getScoreboard().getObjective("health_dummy");
        if (var1 != null) {
            var1.unregister();
        }
        UUID var2 = var0.getUniqueId();
        updateQueue.remove(var2);
        lastHealthValues.remove(var2);
    }

    public static void queueHealthUpdate(Player var0) {
        if (var0 != null && var0.isOnline()) {
            UUID var1 = var0.getUniqueId();
            if (!updateQueue.contains(var1)) {
                updateQueue.offer(var1);
            }
        }
    }

    private static void startUpdateTask() {
        StrikePractice var0 = StrikePractice.getInstance();
        var0.getServer()
                .getScheduler()
                .runTaskTimer(
                        var0,
                        () -> {
                            if (!updateQueue.isEmpty()) {
                                UUID var0x;
                                while ((var0x = updateQueue.poll()) != null) {
                                    Player var1 = Bukkit.getPlayer(var0x);
                                    if (var1 != null && var1.isOnline()) {
                                        int var2 = (int) Math.ceil(var1.getHealth());
                                        if (!lastHealthValues.containsKey(var0x)
                                                || lastHealthValues.get(var0x) != var2) {
                                            lastHealthValues.put(var0x, var2);
                                            Fight var3 = AbstractFight.getCurrentFight(var1);
                                            if (var3 != null) {
                                                for (Player var7 : var3.getPlayersInFight()) {
                                                    if (var7 != null && var7.isOnline()) {
                                                        setHealthScore(var7, var1, var2);
                                                    }
                                                }
                                            } else {
                                                SPDebugger.debug(
                                                        "Player "
                                                                + var1.getName()
                                                                + "'s fight was not found, updating health for all online players.");
                                                for (Player var5 : Bukkit.getOnlinePlayers()) {
                                                    if (var5 != null && var5.isOnline()) {
                                                        setHealthScore(var5, var1, var2);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        20L,
                        10L);
    }

    private static void updatePlayerHealthFor(Player var0, Player var1) {
        if (var1 != null && var1.isOnline()) {
            setHealthScore(var0, var1, (int) Math.ceil(var1.getHealth()));
        }
    }

    private static void setHealthScore(Player var0, Player var1, int var2) {
        if (var0 != null && var0.isOnline() && var1 != null) {
            Scoreboard var3 = var0.getScoreboard();
            Objective var4 = var3.getObjective("health_dummy");
            if (var4 != null) {
                try {
                    var4.getScore(var1.getName()).setScore(var2);
                } catch (IllegalStateException var6) {
                    if (SPDebugger.getDEBUG()) {
                        SPDebugger.debug(
                                "Error updating health bar for "
                                        + var1.getName()
                                        + " on "
                                        + var0.getName()
                                        + "'s scoreboard");
                    }
                    if (SPDebugger.getTRACE()) {
                        var6.printStackTrace();
                    }
                }
            }
        }
    }

    static {
        startUpdateTask();
    }
}
