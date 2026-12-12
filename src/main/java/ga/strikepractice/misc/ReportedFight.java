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
        ReportHook.reportListeners.add(player -> reportedPlayers.add(player.getUniqueId()));
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        if (event.getFight().getRecorder() == null) {
            return;
        }

        RecordedMatch recordedMatch = event.getFight().getRecorder().getRecordedMatch();
        if (recordedMatch == null) {
            return;
        }

        if (event.getWinner() != null) {
            notifyStaffIfReported(event.getWinner(), recordedMatch);
        }
        if (event.getLoser() != null) {
            notifyStaffIfReported(event.getLoser(), recordedMatch);
        }
    }

    private static void notifyStaffIfReported(Player player, RecordedMatch recordedMatch) {
        UUID playerId = player.getUniqueId();
        if (!reportedPlayers.contains(playerId)) {
            return;
        }

        reportedPlayers.remove(playerId);
        CompletableFuture.runAsync(() -> {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                    onlinePlayer.sendMessage(ChatColor.RED + player.getName()
                            + " was reported in their previous recorded fight.");
                    ClickableMessage.sendMessage(onlinePlayer, ChatColor.GOLD + "Click here to replay the fight.",
                            "/replay " + recordedMatch.getUUID() + " killcam 0");
                    onlinePlayer.sendMessage(ChatColor.GRAY
                            + "Consider that replays are not accurate before punishing players!");
                }
            }
        });
    }

    public static class BotDuelListener implements Listener {
        @EventHandler
        public void onBotDuelEnd(BotDuelEndEvent event) {
            if (event.getFight().getRecorder() == null) {
                return;
            }

            RecordedMatch recordedMatch = event.getFight().getRecorder().getRecordedMatch();
            if (recordedMatch != null) {
                ReportedFight.notifyStaffIfReported(event.getPlayer(), recordedMatch);
            }
        }
    }
}
