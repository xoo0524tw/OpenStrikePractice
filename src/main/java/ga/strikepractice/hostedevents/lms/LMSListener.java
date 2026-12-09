package ga.strikepractice.hostedevents.lms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.misc.FightStartEndCommands;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Iterator;
import java.util.UUID;

public class LMSListener implements Listener {

    private final StrikePractice plugin;

    public LMSListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        var1.getPlayer().removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers() != null) {
            if (LMSCommand.lms.hasStarted()
                    && LMSCommand.lms.getAlivePlayers().contains(var1.getPlayer().getName())) {
                var1.getPlayer().setHealth(0.0);
            }
            if (LMSCommand.joined.contains(var1.getPlayer().getName())) {
                if (LMSCommand.lms != null && LMSCommand.lms.hasStarted()) {
                    var1.getPlayer().setHealth(0.0);
                }
                for (String var3 : LMSCommand.joined) {
                    Player var4 = Bukkit.getPlayer(var3);
                    if (var4 != null) {
                        this.plugin.sendMessage(
                                var4,
                                "lms-left",
                                MapUtil.mapOf("<player>", var1.getPlayer().getName()));
                    }
                }
                LMSCommand.joined.remove(var1.getPlayer().getName());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent var1) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers() != null) {
            final Player var2 = var1.getEntity();
            if (LMSCommand.lms.hasStarted()
                    && LMSCommand.lms.getAlivePlayers().contains(var2.getName())) {
                for (String var4 : LMSCommand.lms.getAlivePlayers()) {
                    Player var5 = Bukkit.getPlayer(var4);
                    if (var5 != null) {
                        this.plugin.sendMessage(
                                var5,
                                "lms-death-message",
                                MapUtil.mapOf(
                                        "<player>",
                                        var2.getName(),
                                        "<alive>",
                                        LMSCommand.lms.getAlivePlayers().size() - 1));
                    }
                }
                FightStartEndCommands.executeEndCommands(var2);
                LMSCommand.joined.remove(var2.getName());
                LMSCommand.lms.getAlivePlayers().remove(var2.getName());
                AbstractFight.setCurrentFight(var2, null);
                var2.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                if (this.plugin.getConfiguration().getBoolean("allow-spectating")) {
                    final Location var10 = var2.getLocation().add(0.0, 1.0, 0.0);
                    this.plugin.clear(var2, false, true);
                    (new BukkitRunnable() {

                                public void run() {
                                    if (var2 != null) {
                                        var2.teleport(var10);
                                        LMSListener.this
                                                .plugin
                                                .getSpectatorHandler()
                                                .addSpectator(var2);
                                        LMSCommand.lms.spectators.add(var2.getUniqueId());
                                    }
                                }
                            })
                            .runTaskLater(this.plugin, 5L);
                } else {
                    this.plugin.clear(var2, true, true);
                }
                if (LMSCommand.lms.getAlivePlayers().size() == 1) {
                    Iterator var11 = LMSCommand.lms.getAlivePlayers().iterator();
                    if (var11.hasNext()) {
                        final String var12 = (String) var11.next();
                        final Player var13 = Bukkit.getPlayer(var12);
                        var13.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                        PvPEventEndEvent var6 = new PvPEventEndEvent(LMSCommand.lms, var13);
                        Bukkit.getPluginManager().callEvent(var6);
                        (new BukkitRunnable() {

                                    public void run() {
                                        if (var13 != null) {
                                            AbstractFight.setCurrentFight(var13, null);
                                            LMSListener.this.plugin.clear(var13, true, true);
                                        }
                                        if (LMSCommand.lms != null) {
                                            LMSCommand.lms.setHasStarted(false);
                                            LMSCommand.lms.stop();
                                        }
                                        LMSCommand.joined.remove(var12);
                                    }
                                })
                                .runTaskLater(
                                        this.plugin,
                                        20L
                                                * this.plugin
                                                        .getConfiguration()
                                                        .getInt("wait-before-teleport")
                                                        .intValue());
                        for (Player var8 : Bukkit.getOnlinePlayers()) {
                            this.plugin.sendMessage(
                                    var8, "lms-winner", MapUtil.mapOf("<player>", var12));
                        }
                        UUID var14 = var13.getUniqueId();
                        DefaultPlayerStats.getStats(var14)
                                .setLmsWins(DefaultPlayerStats.getStats(var14).getLMSWins() + 1);
                        for (Location var9 :
                                LocationUtil.getCircleLocations(var13.getLocation(), 5.0F, 32)) {
                            var9.getWorld().spawnEntity(var9, EntityType.FIREWORK);
                        }
                    }
                    LMSCommand.lms.getAlivePlayers().clear();
                }
            }
        }
    }
}
