package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PremiumMatchesCommand implements CommandExecutor {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 3 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("add"))) {
            Player player = Bukkit.getPlayer(args[1]);
            boolean setPremium = args[0].equalsIgnoreCase("set");
            int premiumAmount;
            try {
                premiumAmount = Integer.parseInt(args[2]);
            } catch (NumberFormatException ignored) {
                sender.sendMessage(ChatColor.YELLOW + "/premiummatches add <player> <number>");
                sender.sendMessage(ChatColor.YELLOW + "/premiummatches set <player> <number>");
                return true;
            }
            int newPremium = premiumAmount;
            Scheduler.runAsync(() -> {
                java.util.UUID playerId = player != null ? player.getUniqueId()
                        : Bukkit.getOfflinePlayer(args[1]).getUniqueId();
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId, false, false);
                int premiumMatches = stats.getPremiumMatches();
                stats.setPremiumMatches(setPremium ? newPremium : stats.getPremiumMatches() + newPremium);
                stats.save(false);
                if (setPremium) {
                    sender.sendMessage(ChatColor.GOLD + "Premium matches set to "
                            + newPremium + " for " + (player != null ? player.getName() : playerId));
                } else {
                    sender.sendMessage(ChatColor.GOLD + Integer.toString(newPremium)
                            + " premium matches added for " + (player != null ? player.getName() : playerId));
                }
                int previousPremium = stats.getPremiumMatches() - premiumMatches;
                if (player != null && previousPremium > 0) {
                    player.sendMessage(StrikePractice.getInstance().getPrefix()
                            + ChatColor.GREEN + "You have received " + previousPremium
                            + " premium " + (previousPremium > 1 ? "matches!" : "match!"));
                }
            });
        } else {
            sender.sendMessage(ChatColor.YELLOW + "/premiummatches add <player> <number>");
            sender.sendMessage(ChatColor.YELLOW + "/premiummatches set <player> <number>");
        }
        return true;
    }
}
