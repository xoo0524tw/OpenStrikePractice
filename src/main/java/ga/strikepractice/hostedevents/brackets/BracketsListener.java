package ga.strikepractice.hostedevents.brackets;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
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
import org.bukkit.event.player.PlayerQuitEvent;

public class BracketsListener implements Listener {

    private final StrikePractice plugin;

    public BracketsListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        if (BracketsCommand.brackets != null) {
            if (BracketsCommand.brackets.getPlayers().containsKey(var1.getPlayer().getName())) {
                var1.getPlayer().setHealth(0.0);
                Brackets var2 = BracketsCommand.brackets;
                if (var2 != null && (var2.getP1() == null || var2.getP2() == null)) {
                    return;
                }
                if (!var2.getP1().equals(var1.getPlayer().getName())
                        && !var2.getP2().equals(var1.getPlayer().getName())) {
                    BracketsCommand.brackets.getPlayers().remove(var1.getPlayer().getName());
                    this.plugin.clear(var1.getPlayer(), true, true);
                }
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent var1) {
        if (BracketsCommand.brackets != null && var1.getEntity() instanceof Player) {
            Player var2 = (Player) var1.getEntity();
            if (BracketsCommand.brackets.getPlayers().containsKey(var2.getName())
                    && !AbstractFight.isInFight(var2)) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDuelEnd(DuelEndEvent var1) {
        Brackets var2 = BracketsCommand.brackets;
        if (var2 != null && var2.getCurrentDuel() == var1.getFight()) {
            if (var1.getWinner() != null && var1.getLoser() != null) {
                Bukkit.getScheduler()
                        .runTask(
                                this.plugin,
                                () -> {
                                    if (BracketsCommand.brackets == var2) {
                                        this.handleRoundEnd(
                                                var2, var1.getLoser(), var1.getWinner());
                                    }
                                });
            }
        }
    }

    private void handleRoundEnd(Brackets var1, Player var2, Player var3) {
        if (var1 != null && var2 != null) {
            String var4 = var2.getName();
            if (var4 != null && var1.getPlayers().containsKey(var4)) {
                var1.getPlayers().remove(var4);
                String var5 = var3 == null ? null : var3.getName();
                if (var5 == null) {
                    if (var1.getP1() == null || var1.getP2() == null) {
                        return;
                    }
                    if (var1.getP1().equals(var4)) {
                        var5 = var1.getP2();
                    } else if (var1.getP2().equals(var4)) {
                        var5 = var1.getP1();
                    }
                }
                if (var5 != null) {
                    if (var4.equals(var1.getP1())
                            || var4.equals(var1.getP2())
                            || var5.equals(var1.getP1())
                            || var5.equals(var1.getP2())) {
                        var1.clearCurrentFight();
                    }
                    for (String var7 : var1.getPlayers().keySet()) {
                        Player var8 = Bukkit.getPlayer(var7);
                        if (var8 != null) {
                            this.plugin.sendMessage(
                                    var8,
                                    "brackets-slays",
                                    MapUtil.mapOf("<player1>", var5, "<player2>", var4));
                        }
                    }
                    Player var11 = Bukkit.getPlayer(var5);
                    if (var11 != null && var1.getPlayers().containsKey(var5)) {
                        this.plugin.clear(var11, false, true);
                        var1.getPlayers().put(var5, true);
                    }
                    if (var1.hasEnoughPlayers()) {
                        if (var1.allowSpectating) {
                            var1.spectators.add(var2.getUniqueId());
                        } else {
                            this.plugin.clear(var2, true, true);
                        }
                        if (var11 != null) {
                            var1.teleportToLobby(var11);
                        }
                        var1.startNextFight();
                    } else {
                        this.plugin.clear(var2, true, true);
                        if (var11 != null) {
                            this.plugin.clear(var11, false, true);
                        }
                        String var12 = null;
                        for (String var9 : var1.getPlayers().keySet()) {
                            var12 = var9;
                        }
                        if (var12 != null) {
                            for (Player var16 : Bukkit.getOnlinePlayers()) {
                                this.plugin.sendMessage(
                                        var16, "brackets-winner", MapUtil.mapOf("<player>", var12));
                            }
                        }
                        Player var15 = var12 == null ? null : Bukkit.getPlayer(var12);
                        PvPEventEndEvent var17 = new PvPEventEndEvent(var1, var15);
                        Bukkit.getPluginManager().callEvent(var17);
                        var1.stop();
                        if (var15 != null) {
                            DefaultPlayerStats var10 =
                                    DefaultPlayerStats.getStats(var15.getUniqueId());
                            var10.setBracketsWins(var10.getBracketsWins() + 1);
                        }
                        if (var12 != null) {
                            String var18 =
                                    this.plugin.getConfiguration().getString("brackets.winner-cmd");
                            if (var18 != null && !var18.trim().isEmpty()) {
                                Bukkit.dispatchCommand(
                                        Bukkit.getConsoleSender(),
                                        var18.replace("<player>", var12));
                            }
                        }
                    }
                }
            }
        }
    }
}
