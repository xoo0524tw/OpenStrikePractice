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

    public LanguageItemCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length < 2) {
                var5.sendMessage(ChatColor.GRAY + "/langitem create <language> <slot>");
                var5.sendMessage(ChatColor.GRAY + "/langitem delete <slot>");
            } else if (var4.length == 3) {
                if (var4[0].equalsIgnoreCase("create")) {
                    if (var5.getItemInHand() != null
                            && var5.getItemInHand().getType() != Material.AIR) {
                        int var11;
                        try {
                            var11 = Integer.parseInt(var4[2]);
                        } catch (NumberFormatException var10) {
                            var5.sendMessage(ChatColor.RED + "That's not a number!");
                            return true;
                        }
                        if (var11 > 54 || var11 < 1) {
                            var5.sendMessage(ChatColor.RED + "The slot must be between 1 and 54");
                            return true;
                        }
                        LanguageItem var12 =
                                new LanguageItem(
                                        var5.getItemInHand(), var4[1].replace("_", " "), var11 - 1);
                        this.plugin.languageItems.add(var12);
                        var5.sendMessage(ChatColor.BLUE + "Created a new language item.");
                    } else {
                        var5.sendMessage(ChatColor.RED + "Hold something in your hand.");
                    }
                }
            } else if (var4.length == 2 && var4[0].equalsIgnoreCase("delete")) {
                int var6;
                try {
                    var6 = Integer.parseInt(var4[1]) - 1;
                } catch (NumberFormatException var9) {
                    var5.sendMessage(ChatColor.RED + "That's not a number!");
                    return true;
                }
                Iterator var7 = this.plugin.languageItems.iterator();
                while (var7.hasNext()) {
                    LanguageItem var8 = (LanguageItem) var7.next();
                    if (var8.getSlot() == var6) {
                        var7.remove();
                        var5.sendMessage(
                                ChatColor.BLUE
                                        + "Deleted an old language item. (slot "
                                        + var4[1]
                                        + ")");
                        break;
                    }
                }
            }
        }
        return true;
    }
}
