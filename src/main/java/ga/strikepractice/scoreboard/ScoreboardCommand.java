package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.playersettings.PlayerSettings;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ScoreboardCommand implements CommandExecutor {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            PlayerSettings.getPlayerSettings(player)
                    .setScoreboardDisabled(!PlayerSettings.getPlayerSettings(player).isScoreboardDisabled());
            ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
            StrikePractice plugin = StrikePractice.getInstance();
            if (PlayerSettings.getPlayerSettings(player).isScoreboardDisabled()) {
                plugin.sendMessage(player, "scoreboard-disabled");
            } else {
                plugin.sendMessage(player, "scoreboard-enabled");
            }
        }
        return true;
    }
}
