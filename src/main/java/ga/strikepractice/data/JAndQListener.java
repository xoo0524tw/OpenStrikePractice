package ga.strikepractice.data;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.requests.FightRequest;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.playerkits.PlayerKitsManager;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.PracticeUtils;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class JAndQListener implements Listener {
    public static final String LOADING_DATA = "StrikePracticeLoadingPlayerData";
    private final StrikePractice plugin;

    public JAndQListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        long now = System.currentTimeMillis();
        final Player player = event.getPlayer();
        player.setMetadata("StrikePracticeLoadingPlayerData", new FixedMetadataValue(this.plugin, true));
        player.setWalkSpeed(0.2F);
        if (this.plugin.getConfiguration().getBoolean("join-lobby-teleport")) {
            (new BukkitRunnable() {
                public void run() {
                    JAndQListener.this.plugin.clear(player, true, true);
                }
            }).runTaskLater(this.plugin, 2L);
        }
        Scheduler.runAsync(() -> {
            UUID playerId = event.getPlayer().getUniqueId();
            if (PracticeUtils.lastLobby != null && PermissionsManager.hasPermission(player, Permission.UPDATE)) {
                player.sendMessage(PracticeUtils.lastLobby);
            }
            try {
                this.plugin.getDatabaseManager().updatePlayerName(player);
            } catch (Exception failure) {
                failure.printStackTrace();
                Scheduler.runSync(() ->
                        player.kickPlayer("StrikePractice >> Database error. Contact admins or check console."));
                return;
            }
            try {
                PlayerKits playerKits = this.plugin.getPlayerKitsHandler().loadFromFile(playerId);
                new PlayerSettings(playerId);
                new DefaultPlayerStats(playerId, false);
                if (StrikePractice.disabling) {
                    return;
                }
                this.plugin.getPlayerKitsHandler().setPlayerKits(player, playerKits);
                player.removeMetadata("StrikePracticeLoadingPlayerData", this.plugin);
                long joinTime = System.currentTimeMillis();
                Bukkit.getLogger().info("Loaded " + player.getName() + "'s data in " + (joinTime - now) + " ms.");
            } catch (Exception failure) {
                failure.printStackTrace();
                Scheduler.runSync(() -> player.kickPlayer(
                        "StrikePractice >> Error while loading your data. Contact admins or check console."));
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (StrikePractice.disabling) {
            return;
        }

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        PlayerKits playerKits = this.plugin.getPlayerKitsHandler().getPlayerKits(player, false);
        player.removeMetadata("StrikePracticeRollbackRateAlerts", this.plugin);
        player.removeMetadata(PlayerKitsManager.PLAYERKITS_META, this.plugin);
        FightRequest.clearAll(player);
        player.removeMetadata("StrikePracticeRankedQueue", this.plugin);
        player.removeMetadata("StrikePractice2v2RankedQueue", this.plugin);
        Duel.eloFights.remove(playerId);
        if (player.hasMetadata("StrikePracticeLoadingPlayerData")) {
            DefaultPlayerStats stats = DefaultPlayerStats.getStats().remove(playerId);
            if (!(stats != null && stats.loaded)) {
                return;
            }

            Bukkit.getLogger().warning(player.getName()
                    + " left while LOADING_DATA was present but stats were loaded. If they have lost their stats please report it to Toppe");
        } else {
            Scheduler.runAsync(() -> {
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId, false);
                if (stats != null) {
                    stats.save();
                }
                DefaultPlayerStats.getStats().remove(playerId);
                if (playerKits != null) {
                    playerKits.savePlayerKitsToFile();
                }
                PlayerSettings.getPlayerSettings(playerId).save();
                PlayerSettings.getSettings().remove(playerId);
            });
        }
    }
}
