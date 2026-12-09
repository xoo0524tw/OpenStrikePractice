package ga.strikepractice.playerkits.customkit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommandCompleter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

@CommandCompleter(firstArgument = "items")
public class CustomKitCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public CustomKitCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            if (var4.length > 0 && var4[0].equalsIgnoreCase("items")) {
                if (PermissionsManager.hasPermission(var1, Permission.ADMIN)) {
                    Inventory var5 = Bukkit.createInventory(null, 54, "Edit Custom Kit Items");
                    if (this.plugin.getConfiguration().get("custom-kit.items") != null) {
                        for (Object var7 :
                                this.plugin.getConfiguration().getList("custom-kit.items")) {
                            if (var7 instanceof ItemStack) {
                                var5.addItem(new ItemStack[] {(ItemStack) var7});
                            }
                        }
                    }
                    ((Player) var1).openInventory(var5);
                } else {
                    var1.sendMessage(ChatColor.RED + "No permission.");
                }
                return true;
            }
            this.plugin.getPlayerKitsHandler().openCustomKit((Player) var1);
        }
        return true;
    }
}
