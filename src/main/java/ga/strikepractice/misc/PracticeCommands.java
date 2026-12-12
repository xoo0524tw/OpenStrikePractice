package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.WeatherType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;

public class PracticeCommands implements CommandExecutor {
    private static final String[] COMMANDS =
            new String[] {"night", "day", "sun", "report", "ping", "practicecommands"};

    private final StrikePractice plugin;

    public PracticeCommands(StrikePractice plugin) {
        this.plugin = plugin;
        StringBuilder builder = new StringBuilder("Player practice commands registered: ");
        String separator = "";
        for (String command : COMMANDS) {
            PluginCommand registeredCommand = plugin.getCommand(command);
            if (registeredCommand != null) {
                registeredCommand.setExecutor(this);
                builder.append(separator).append(command);
                separator = ", ";
            }
        }
        Bukkit.getLogger().info(builder.toString());
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players may use these commands.");
            return false;
        }
        Player player = (Player) sender;
        switch (command.getName()) {
            case "practicecommands":
                player.sendMessage(this.plugin.getPrefix() + "Practice Player Commands:");
                StringBuilder builder = new StringBuilder();
                String separator = "";
                for (String currentCommand : COMMANDS) {
                    builder.append(separator + "/" + currentCommand);
                    separator = ", ";
                }
                player.sendMessage(this.plugin.getPrefix() + builder);
                break;
            case "night":
                player.setPlayerTime(18000L, false);
                break;
            case "day":
                player.setPlayerTime(6000L, false);
                break;
            case "sun":
                player.setPlayerWeather(WeatherType.CLEAR);
                player.setPlayerTime(6000L, false);
                break;
            case "ping":
                if (args.length > 0) {
                    Player targetPlayer = Bukkit.getPlayer(args[0]);
                    if (targetPlayer == null) {
                        this.plugin.sendMessage(player, "not-online");
                    } else {
                        player.sendMessage(String.format(String.format("%s%s's ping is %%s ms.",
                                this.plugin.getPrefix(), targetPlayer.getName()),
                                this.plugin.getNMSProvider().getAccess().getPing(targetPlayer)));
                    }
                } else {
                    player.sendMessage(String.format(String.format(
                            "%sYour ping is %%s ms.", this.plugin.getPrefix()),
                            this.plugin.getNMSProvider().getAccess().getPing(player)));
                }
                break;
            case "report":
                if (args.length == 0) {
                    player.sendMessage(ChatColor.RED + "/report <player/reason>");
                    return true;
                }
                StringBuilder aliasBuilder = new StringBuilder();
                for (String alias : args) {
                    aliasBuilder.append(alias).append(" ");
                }
                String aliasesText = aliasBuilder.toString();
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                        onlinePlayer.sendMessage(this.plugin.getPrefix() + ChatColor.RED + player.getName()
                                + " reported: " + aliasesText);
                    }
                }
                player.sendMessage(this.plugin.getPrefix() + "Reported: " + aliasesText);
        }
        return true;
    }
}
