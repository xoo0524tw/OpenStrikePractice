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

    public SpectatorCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (PvPEvent.isInEvent(player) || AbstractFight.isInFight(player)) {
                this.plugin.sendMessage(player, "can-not-do-while-in-match");
            } else if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
            } else if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                this.plugin.getSpectatorHandler().removeSpectator(player, true);
            } else if (args.length == 0) {
                player.openInventory(this.plugin.getSpectatorHandler().getSpecateMatchesInventory());
            } else {
                Player targetPlayer = Bukkit.getPlayer(args[0]);
                if (targetPlayer == null) {
                    this.plugin.sendMessage(player, "not-online");
                    return true;
                }
                Fight fight = AbstractFight.getCurrentFight(targetPlayer);
                if (fight == null) {
                    this.plugin.sendMessage(player, "not-in-fight");
                } else if (fight.getArena() != null && fight.getArena().getCenter() != null) {
                    for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                        if (AbstractFight.isInFight(onlinePlayer)) {
                            onlinePlayer.hidePlayer(player);
                        }
                    }
                    this.plugin.getSpectatorHandler().getSpectatingMap().put(player.getUniqueId(), fight);
                    Teleporter.teleport(player, fight.getArena().getCenter());
                    this.plugin.getSpectatorHandler().addSpectator(player, fight);
                } else {
                    player.sendMessage(ChatColor.RED + "Invalid arena!");
                }
            }
        }
        return true;
    }
}
