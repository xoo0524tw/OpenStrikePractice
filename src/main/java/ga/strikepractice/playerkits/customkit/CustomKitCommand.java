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

    public CustomKitCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            if (args.length > 0 && args[0].equalsIgnoreCase("items")) {
                if (PermissionsManager.hasPermission(sender, Permission.ADMIN)) {
                    Inventory inventory = Bukkit.createInventory(null, 54, "Edit Custom Kit Items");
                    if (this.plugin.getConfiguration().get("custom-kit.items") != null) {
                        for (Object configuredItem : this.plugin.getConfiguration().getList("custom-kit.items")) {
                            if (configuredItem instanceof ItemStack) {
                                inventory.addItem(new ItemStack[] {(ItemStack) configuredItem});
                            }
                        }
                    }
                    ((Player) sender).openInventory(inventory);
                } else {
                    sender.sendMessage(ChatColor.RED + "No permission.");
                }
                return true;
            }
            this.plugin.getPlayerKitsHandler().openCustomKit((Player) sender);
        }
        return true;
    }
}
