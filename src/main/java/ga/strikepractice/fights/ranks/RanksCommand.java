package ga.strikepractice.fights.ranks;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RanksCommand implements CommandExecutor {

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length > 0) {
            Player var5 = Bukkit.getPlayer(var4[0]);
            if (var5 != null) {
                var1.sendMessage(
                        var5.getName()
                                + "'s rank is "
                                + StrikePractice.getInstance()
                                        .getRankManager()
                                        .getRank(var5)
                                        .getName());
                return true;
            }
        }
        var1.sendMessage(StrikePractice.getInstance().getPrefix() + ChatColor.GREEN + "All ranks:");
        var1.sendMessage("");
        Rank var8 =
                var1 instanceof Player
                        ? StrikePractice.getInstance().getRankManager().getRank((Player) var1)
                        : null;
        for (Rank var7 : StrikePractice.getInstance().getRankManager().getRanks()) {
            if (var8 == var7) {
                var1.sendMessage(
                        ChatColor.BOLD
                                + var7.getName()
                                + ChatColor.GRAY
                                + ChatColor.BOLD
                                + " ("
                                + var7.getMinElo()
                                + "-"
                                + var7.getMaxElo()
                                + ")");
            } else {
                var1.sendMessage(
                        var7.getName()
                                + ChatColor.GRAY
                                + " ("
                                + var7.getMinElo()
                                + "-"
                                + var7.getMaxElo()
                                + ")");
            }
        }
        if (var1 instanceof Player) {
            var1.sendMessage("");
            StrikePractice.getInstance().getRankManager().sendMessage((Player) var1);
        }
        return true;
    }
}
