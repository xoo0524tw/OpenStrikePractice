package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class SurrenderCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public SurrenderCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (!(var1 instanceof Player)) {
            return true;
        }
        Player var5 = (Player) var1;
        Fight var6 = AbstractFight.getCurrentFight(var5);
        if (var6 != null && var6.hasStarted() && !var6.hasEnded()) {
            if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                this.plugin.sendMessage(var5, "not-in-fight");
                return true;
            }
            if (var6 instanceof FFAFight) {
                AbstractFight.setCurrentFight(var5, null);
                this.plugin.clear(var5, true, true);
                return true;
            }
            Party var7 = Party.getParty(var5);
            if (var7 != null && var7.getOwnerPlayer() != var5) {
                this.plugin.sendMessage(var5, "must-own-party");
                return true;
            }
            if (var6 instanceof BestOfFight) {
                BestOfFight var8 = (BestOfFight) var6;
                var8.setBestOf(null);
            }
            if (var6 instanceof BotFight) {
                var6.getPlayersInFight()
                        .forEach(
                                var1x -> {
                                    if (var1x != null && var1x.isOnline()) {
                                        var6.handleDeath(var1x);
                                    }
                                });
                this.plugin.sendMessage(var5, "surrender");
                return true;
            }
            if (var6 instanceof Duel) {
                var6.handleDeath(var5);
                this.plugin.practiceUtils.lobby(var5);
                return true;
            }
            List var12 = var6.getOpponents(var5);
            Player var9 = var12.isEmpty() ? null : Bukkit.getPlayer((String) var12.get(0));
            if (var9 == null) {
                this.plugin.sendMessage(var5, "not-in-fight");
                return true;
            }
            StrikePractice.getAPI().forceWinRound(var9);
            this.plugin.sendMessage(var5, "surrender");
            for (Player var11 : var6.getPlayersInFight()) {
                if (var5 != var11) {
                    this.plugin.sendMessage(
                            var11, "surrender-announce", MapUtil.mapOf("<player>", var5.getName()));
                }
            }
            for (Player var14 : var6.getSpectators()) {
                if (var5 != var14) {
                    this.plugin.sendMessage(
                            var14, "surrender-announce", MapUtil.mapOf("<player>", var5.getName()));
                }
            }
            return true;
        } else {
            this.plugin.sendMessage(var5, "not-in-fight");
            return true;
        }
    }
}
