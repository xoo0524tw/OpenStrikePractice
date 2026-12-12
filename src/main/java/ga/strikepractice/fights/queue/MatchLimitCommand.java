package ga.strikepractice.fights.queue;

import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CommandCompleter(firstArgument = {"update", "add", "set"})
public class MatchLimitCommand implements CommandExecutor {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("update")) {
            Player player = Bukkit.getPlayer(args[1]);
            if (player == null) {
                sender.sendMessage(ChatColor.RED + "The player is not online!");
            } else {
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
                stats.checkAndResetNow();
                sender.sendMessage(ChatColor.GREEN + "Update done!");
                sender.sendMessage(ChatColor.GREEN + "Rankeds left: " + stats.getRankedsLeft());
                sender.sendMessage(ChatColor.GREEN + "Unrankeds left: " + stats.getUnrankedsLeft());
            }
        } else if (args.length == 4 && (args[1].equalsIgnoreCase("ranked") || args[1].equalsIgnoreCase("unranked"))
                && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("add"))) {
            Player player = Bukkit.getPlayer(args[2]);
            boolean ranked = args[1].equalsIgnoreCase("ranked");
            boolean setLimit = args[0].equalsIgnoreCase("set");
            int amount = 0;
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException ignored) {
                sender.sendMessage(ChatColor.YELLOW + "/matchlimit add unranked/ranked <player> <number>");
                sender.sendMessage(ChatColor.YELLOW + "/matchlimit set unranked/ranked <player> <number>");
                sender.sendMessage(ChatColor.YELLOW + "/matchlimit update <player>");
                return true;
            }
            int newLimit = amount;
            Scheduler.runAsync(() -> {
                java.util.UUID playerId = player != null ? player.getUniqueId()
                        : Bukkit.getOfflinePlayer(args[2]).getUniqueId();
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId, false, false);
                if (ranked) {
                    stats.setRankedsLeft(setLimit ? newLimit : stats.getRankedsLeft() + newLimit);
                } else {
                    stats.setUnrankedsLeft(setLimit ? newLimit : stats.getUnrankedsLeft() + newLimit);
                }
                stats.save(false);
                if (setLimit) {
                    sender.sendMessage(ChatColor.GOLD + (ranked ? "Rankeds" : "Unrankeds")
                            + " set to " + newLimit + " for " + (player != null ? player.getName() : playerId));
                } else {
                    sender.sendMessage(ChatColor.GOLD + Integer.toString(newLimit)
                            + (ranked ? " rankeds" : " unrankeds")
                            + " added for " + (player != null ? player.getName() : playerId));
                }
            });
        } else {
            sender.sendMessage(ChatColor.YELLOW + "/matchlimit add unranked/ranked <player> <number>");
            sender.sendMessage(ChatColor.YELLOW + "/matchlimit set unranked/ranked <player> <number>");
            sender.sendMessage(ChatColor.YELLOW + "/matchlimit update <player>");
        }
        return true;
    }
}
