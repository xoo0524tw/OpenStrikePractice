package ga.strikepractice.spectator;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpectatorCommand implements CommandExecutor {

    private final StrikePractice plugin;

    public SpectatorCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (PvPEvent.isInEvent(var5) || AbstractFight.isInFight(var5)) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-match");
            } else if (Party.getParty(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-party");
            } else if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                this.plugin.getSpectatorHandler().removeSpectator(var5, true);
            } else if (var4.length == 0) {
                var5.openInventory(this.plugin.getSpectatorHandler().getSpecateMatchesInventory());
            } else {
                Player var6 = Bukkit.getPlayer(var4[0]);
                if (var6 == null) {
                    this.plugin.sendMessage(var5, "not-online");
                    return true;
                }
                Fight var7 = AbstractFight.getCurrentFight(var6);
                if (var7 == null) {
                    this.plugin.sendMessage(var5, "not-in-fight");
                } else if (var7.getArena() != null && var7.getArena().getCenter() != null) {
                    for (Player var9 : Bukkit.getOnlinePlayers()) {
                        if (AbstractFight.isInFight(var9)) {
                            var9.hidePlayer(var5);
                        }
                    }
                    this.plugin
                            .getSpectatorHandler()
                            .getSpectatingMap()
                            .put(var5.getUniqueId(), var7);
                    Teleporter.teleport(var5, var7.getArena().getCenter());
                    this.plugin.getSpectatorHandler().addSpectator(var5, var7);
                } else {
                    var5.sendMessage(ChatColor.RED + "Invalid arena!");
                }
            }
        }
        return true;
    }
}
