package ga.strikepractice.fights.ranks;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RanksCommand implements CommandExecutor {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0) {
            Player player = Bukkit.getPlayer(args[0]);
            if (player != null) {
                sender.sendMessage(player.getName() + "'s rank is " + StrikePractice.getInstance()
                        .getRankManager().getRank(player).getName());
                return true;
            }
        }
        sender.sendMessage(StrikePractice.getInstance().getPrefix() + ChatColor.GREEN + "All ranks:");
        sender.sendMessage("");
        Rank rank = sender instanceof Player
                ? StrikePractice.getInstance().getRankManager().getRank((Player) sender) : null;
        for (Rank currentRank : StrikePractice.getInstance().getRankManager().getRanks()) {
            if (rank == currentRank) {
                sender.sendMessage(ChatColor.BOLD + currentRank.getName() + ChatColor.GRAY + ChatColor.BOLD
                        + " (" + currentRank.getMinElo() + "-" + currentRank.getMaxElo() + ")");
            } else {
                sender.sendMessage(currentRank.getName() + ChatColor.GRAY + " (" + currentRank.getMinElo()
                        + "-" + currentRank.getMaxElo() + ")");
            }
        }
        if (sender instanceof Player) {
            sender.sendMessage("");
            StrikePractice.getInstance().getRankManager().sendMessage((Player) sender);
        }
        return true;
    }
}
