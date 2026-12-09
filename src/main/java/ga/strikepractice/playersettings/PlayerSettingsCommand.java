package ga.strikepractice.playersettings;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PlayerSettingsCommand implements CommandExecutor {
    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            PlayerSettingsInventory.settingsInventory.openInventory((Player) var1);
        }
        return true;
    }
}
