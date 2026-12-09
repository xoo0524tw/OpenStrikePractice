package ga.strikepractice.hostedevents.sumo;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class SumoListener implements Listener {
    private final StrikePractice plugin;

    public SumoListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        if (SumoCommand.sumo != null) {
            if (SumoCommand.sumo.getPlayers().containsKey(var1.getPlayer().getName())) {
                var1.getPlayer().setHealth(0.0);
                Sumo var2 = SumoCommand.sumo;
                if (var2 == null || var2.getP1() == null || var2.getP2() == null) {
                    return;
                }
                if (!var2.getP1().equals(var1.getPlayer().getName())
                        && !var2.getP2().equals(var1.getPlayer().getName())) {
                    SumoCommand.sumo.getPlayers().remove(var1.getPlayer().getName());
                    this.plugin.clear(var1.getPlayer(), true, true);
                }
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent var1) {
        if (SumoCommand.sumo != null && var1.getEntity() instanceof Player) {
            Player var2 = (Player) var1.getEntity();
            if (SumoCommand.sumo.getPlayers().containsKey(var2.getName())
                    && !AbstractFight.isInFight(var2)) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent var1) {
        if (SumoCommand.sumo != null) {
            Player var2 = var1.getEntity();
            String var3 = var2.getName();
            if (var3 != null) {
                if (SumoCommand.sumo.getPlayers().containsKey(var3)) {
                    SumoCommand.sumo.getPlayers().remove(var3);
                    if (SumoCommand.sumo.getP1() == null || SumoCommand.sumo.getP2() == null) {
                        return;
                    }
                    String var4 = null;
                    if (SumoCommand.sumo.getP1().equals(var3)) {
                        var4 = SumoCommand.sumo.getP2();
                    } else if (SumoCommand.sumo.getP2().equals(var3)) {
                        var4 = SumoCommand.sumo.getP1();
                    }
                    if (var4 == null) {
                        return;
                    }
                    for (String var6 : SumoCommand.sumo.getPlayers().keySet()) {
                        Player var7 = Bukkit.getPlayer(var6);
                        if (var7 != null) {
                            this.plugin.sendMessage(
                                    var7,
                                    "sumo-slays",
                                    MapUtil.mapOf("<player1>", var4, "<player2>", var3));
                        }
                    }
                    Player var9 = Bukkit.getPlayer(var4);
                    this.plugin.clear(var9, false, true);
                    SumoCommand.sumo.getPlayers().put(var9.getName(), true);
                    if (SumoCommand.sumo.hasEnoughPlayers()) {
                        SumoCommand.sumo.startNextFight();
                        SumoCommand.sumo.teleportToLobby(var9);
                        if (this.plugin.getConfiguration().getBoolean("sumo.allow-spectating")) {
                            SumoCommand.sumo.spectators.add(var2.getUniqueId());
                        } else {
                            this.plugin.clear(var2, true, true);
                        }
                    } else {
                        this.plugin.clear(var2, true, true);
                        this.plugin.clear(var9, false, true);
                        String var10 = null;
                        for (String var8 : SumoCommand.sumo.getPlayers().keySet()) {
                            var10 = var8;
                        }
                        for (Player var14 : Bukkit.getOnlinePlayers()) {
                            this.plugin.sendMessage(
                                    var14, "sumo-winner", MapUtil.mapOf("<player>", var10));
                        }
                        PvPEventEndEvent var13 = new PvPEventEndEvent(SumoCommand.sumo, var9);
                        Bukkit.getPluginManager().callEvent(var13);
                        SumoCommand.sumo.stop();
                        DefaultPlayerStats var15 = DefaultPlayerStats.getStats(var9.getUniqueId());
                        var15.setSumoWins(var15.getSumoWins() + 1);
                        if (var10 != null) {
                            Bukkit.dispatchCommand(
                                    Bukkit.getConsoleSender(),
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sumo.winner-cmd")
                                            .replace("<player>", var10));
                        }
                    }
                }
            }
        }
    }
}
