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

    public PracticeCommands(StrikePractice var1) {
        this.plugin = var1;
        StringBuilder var2 = new StringBuilder("Player practice commands registered: ");
        String var3 = "";
        for (String var7 : COMMANDS) {
            PluginCommand var8 = var1.getCommand(var7);
            if (var8 != null) {
                var8.setExecutor(this);
                var2.append(var3).append(var7);
                var3 = ", ";
            }
        }
        Bukkit.getLogger().info(var2.toString());
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (!(var1 instanceof Player)) {
            var1.sendMessage("Only players may use these commands.");
            return false;
        }
        Player var5 = (Player) var1;
        switch (var2.getName()) {
            case "practicecommands":
                var5.sendMessage(this.plugin.getPrefix() + "Practice Player Commands:");
                StringBuilder var14 = new StringBuilder();
                String var9 = "";
                for (String var22 : COMMANDS) {
                    var14.append(var9 + "/" + var22);
                    var9 = ", ";
                }
                var5.sendMessage(this.plugin.getPrefix() + var14);
                break;
            case "night":
                var5.setPlayerTime(18000L, false);
                break;
            case "day":
                var5.setPlayerTime(6000L, false);
                break;
            case "sun":
                var5.setPlayerWeather(WeatherType.CLEAR);
                var5.setPlayerTime(6000L, false);
                break;
            case "ping":
                if (var4.length > 0) {
                    Player var16 = Bukkit.getPlayer(var4[0]);
                    if (var16 == null) {
                        this.plugin.sendMessage(var5, "not-online");
                    } else {
                        var5.sendMessage(
                                String.format(
                                        String.format(
                                                "%s%s's ping is %%s ms.",
                                                this.plugin.getPrefix(), var16.getName()),
                                        this.plugin.getNMSProvider().getAccess().getPing(var16)));
                    }
                } else {
                    var5.sendMessage(
                            String.format(
                                    String.format(
                                            "%sYour ping is %%s ms.", this.plugin.getPrefix()),
                                    this.plugin.getNMSProvider().getAccess().getPing(var5)));
                }
                break;
            case "report":
                if (var4.length == 0) {
                    var5.sendMessage(ChatColor.RED + "/report <player/reason>");
                    return true;
                }
                StringBuilder var8 = new StringBuilder();
                for (String var13 : var4) {
                    var8.append(var13).append(" ");
                }
                String var15 = var8.toString();
                for (Player var20 : Bukkit.getOnlinePlayers()) {
                    if (PermissionsManager.hasPermission(var20, Permission.STAFF)) {
                        var20.sendMessage(
                                this.plugin.getPrefix()
                                        + ChatColor.RED
                                        + var5.getName()
                                        + " reported: "
                                        + var15);
                    }
                }
                var5.sendMessage(this.plugin.getPrefix() + "Reported: " + var15);
        }
        return true;
    }
}
