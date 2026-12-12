package ga.strikepractice.language;

import ga.strikepractice.StrikePractice;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LanguageCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public LanguageCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length == 0) {
                LanguageManager.open(player, this.plugin);
            } else {
                LanguageManager.openSearched(this.plugin, player, args[0]);
            }
        }
        return true;
    }
}
