package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.playersettings.PlayerSettings;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ScoreboardCommand implements CommandExecutor {
    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            PlayerSettings.getPlayerSettings(var5)
                    .setScoreboardDisabled(
                            !PlayerSettings.getPlayerSettings(var5).isScoreboardDisabled());
            ScoreboardUpdater.addUpdateNextTick(var5.getUniqueId());
            StrikePractice var6 = StrikePractice.getInstance();
            if (PlayerSettings.getPlayerSettings(var5).isScoreboardDisabled()) {
                var6.sendMessage(var5, "scoreboard-disabled");
            } else {
                var6.sendMessage(var5, "scoreboard-enabled");
            }
        }
        return true;
    }
}
