package ga.strikepractice.misc;

import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.ClickableMessage;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class ReportedFight implements Listener {

    private static final Set<UUID> reportedPlayers = ConcurrentHashMap.newKeySet();

    public ReportedFight() {
        ReportHook.reportListeners.add(var0 -> reportedPlayers.add(var0.getUniqueId()));
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent var1) {
        if (var1.getFight().getRecorder() != null) {
            RecordedMatch var2 = var1.getFight().getRecorder().getRecordedMatch();
            if (var2 != null) {
                if (var1.getWinner() != null) {
                    notifyStaffIfReported(var1.getWinner(), var2);
                }
                if (var1.getLoser() != null) {
                    notifyStaffIfReported(var1.getLoser(), var2);
                }
            }
        }
    }

    private static void notifyStaffIfReported(Player var0, RecordedMatch var1) {
        UUID var2 = var0.getUniqueId();
        if (reportedPlayers.contains(var2)) {
            reportedPlayers.remove(var2);
            CompletableFuture.runAsync(
                    () -> {
                        for (Player var3 : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(var3, Permission.STAFF)) {
                                var3.sendMessage(
                                        ChatColor.RED
                                                + var0.getName()
                                                + " was reported in their previous recorded fight.");
                                ClickableMessage.sendMessage(
                                        var3,
                                        ChatColor.GOLD + "Click here to replay the fight.",
                                        "/replay " + var1.getUUID() + " killcam 0");
                                var3.sendMessage(
                                        ChatColor.GRAY
                                                + "Consider that replays are not accurate before punishing players!");
                            }
                        }
                    });
        }
    }

    public static class BotDuelListener implements Listener {

        @EventHandler
        public void onBotDuelEnd(BotDuelEndEvent var1) {
            if (var1.getFight().getRecorder() != null) {
                RecordedMatch var2 = var1.getFight().getRecorder().getRecordedMatch();
                if (var2 != null) {
                    ReportedFight.notifyStaffIfReported(var1.getPlayer(), var2);
                }
            }
        }
    }
}
