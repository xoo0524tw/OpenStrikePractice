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

    public JAndQListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent var1) {
        long var2 = System.currentTimeMillis();
        final Player var4 = var1.getPlayer();
        var4.setMetadata(
                "StrikePracticeLoadingPlayerData", new FixedMetadataValue(this.plugin, true));
        var4.setWalkSpeed(0.2F);
        if (this.plugin.getConfiguration().getBoolean("join-lobby-teleport")) {
            (new BukkitRunnable() {

                        public void run() {
                            JAndQListener.this.plugin.clear(var4, true, true);
                        }
                    })
                    .runTaskLater(this.plugin, 2L);
        }
        Scheduler.runAsync(
                () -> {
                    UUID var5 = var1.getPlayer().getUniqueId();
                    if (PracticeUtils.lastLobby != null
                            && PermissionsManager.hasPermission(var4, Permission.UPDATE)) {
                        var4.sendMessage(PracticeUtils.lastLobby);
                    }
                    try {
                        this.plugin.getDatabaseManager().updatePlayerName(var4);
                    } catch (Exception var10) {
                        var10.printStackTrace();
                        Scheduler.runSync(
                                () ->
                                        var4.kickPlayer(
                                                "StrikePractice >> Database error. Contact admins or check console."));
                        return;
                    }
                    try {
                        PlayerKits var6 = this.plugin.getPlayerKitsHandler().loadFromFile(var5);
                        new PlayerSettings(var5);
                        new DefaultPlayerStats(var5, false);
                        if (StrikePractice.disabling) {
                            return;
                        }
                        this.plugin.getPlayerKitsHandler().setPlayerKits(var4, var6);
                        var4.removeMetadata("StrikePracticeLoadingPlayerData", this.plugin);
                        long var7 = System.currentTimeMillis();
                        Bukkit.getLogger()
                                .info(
                                        "Loaded "
                                                + var4.getName()
                                                + "'s data in "
                                                + (var7 - var2)
                                                + " ms.");
                    } catch (Exception var9) {
                        var9.printStackTrace();
                        Scheduler.runSync(
                                () ->
                                        var4.kickPlayer(
                                                "StrikePractice >> Error while loading your data. Contact admins or check console."));
                    }
                });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        if (!StrikePractice.disabling) {
            Player var2 = var1.getPlayer();
            UUID var3 = var2.getUniqueId();
            PlayerKits var4 = this.plugin.getPlayerKitsHandler().getPlayerKits(var2, false);
            var2.removeMetadata("StrikePracticeRollbackRateAlerts", this.plugin);
            var2.removeMetadata(PlayerKitsManager.PLAYERKITS_META, this.plugin);
            FightRequest.clearAll(var2);
            var2.removeMetadata("StrikePracticeRankedQueue", this.plugin);
            var2.removeMetadata("StrikePractice2v2RankedQueue", this.plugin);
            Duel.eloFights.remove(var3);
            if (var2.hasMetadata("StrikePracticeLoadingPlayerData")) {
                DefaultPlayerStats var5 = DefaultPlayerStats.getStats().remove(var3);
                if (var5 != null && var5.loaded) {
                    Bukkit.getLogger()
                            .warning(
                                    var2.getName()
                                            + " left while LOADING_DATA was present but stats were loaded. If they have lost their stats please report it to Toppe");
                }
            } else {
                Scheduler.runAsync(
                        () -> {
                            DefaultPlayerStats var2x = DefaultPlayerStats.getStats(var3, false);
                            if (var2x != null) {
                                var2x.save();
                            }
                            DefaultPlayerStats.getStats().remove(var3);
                            if (var4 != null) {
                                var4.savePlayerKitsToFile();
                            }
                            PlayerSettings.getPlayerSettings(var3).save();
                            PlayerSettings.getSettings().remove(var3);
                        });
            }
        }
    }
}
