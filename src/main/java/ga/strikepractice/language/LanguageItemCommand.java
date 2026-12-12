package ga.strikepractice.language;

import ga.strikepractice.StrikePractice;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Iterator;

public class LanguageItemCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public LanguageItemCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length < 2) {
                player.sendMessage(ChatColor.GRAY + "/langitem create <language> <slot>");
                player.sendMessage(ChatColor.GRAY + "/langitem delete <slot>");
            } else if (args.length == 3) {
                if (args[0].equalsIgnoreCase("create")) {
                    if (player.getItemInHand() != null && player.getItemInHand().getType() != Material.AIR) {
                        int page;
                        try {
                            page = Integer.parseInt(args[2]);
                        } catch (NumberFormatException ignored) {
                            player.sendMessage(ChatColor.RED + "That's not a number!");
                            return true;
                        }
                        if (page > 54 || page < 1) {
                            player.sendMessage(ChatColor.RED + "The slot must be between 1 and 54");
                            return true;
                        }
                        LanguageItem languageItem = new LanguageItem(player.getItemInHand(),
                                args[1].replace("_", " "), page - 1);
                        this.plugin.languageItems.add(languageItem);
                        player.sendMessage(ChatColor.BLUE + "Created a new language item.");
                    } else {
                        player.sendMessage(ChatColor.RED + "Hold something in your hand.");
                    }
                }
            } else if (args.length == 2 && args[0].equalsIgnoreCase("delete")) {
                int index;
                try {
                    index = Integer.parseInt(args[1]) - 1;
                } catch (NumberFormatException ignored) {
                    player.sendMessage(ChatColor.RED + "That's not a number!");
                    return true;
                }
                Iterator iterator = this.plugin.languageItems.iterator();
                while (iterator.hasNext()) {
                    LanguageItem languageItem = (LanguageItem) iterator.next();
                    if (languageItem.getSlot() == index) {
                        iterator.remove();
                        player.sendMessage(ChatColor.BLUE + "Deleted an old language item. (slot " + args[1] + ")");
                        break;
                    }
                }
            }
        }
        return true;
    }
}
