package ga.strikepractice.language;

import ga.strikepractice.StrikePractice;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LanguageCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public LanguageCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length == 0) {
                LanguageManager.open(var5, this.plugin);
            } else {
                LanguageManager.openSearched(this.plugin, var5, var4[0]);
            }
        }
        return true;
    }
}
