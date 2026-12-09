package ga.strikepractice.spawnitems;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.stream.Collectors;

public class SpawnItemCommand implements CommandExecutor, TabCompleter {

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        StrikePractice var5 = StrikePractice.getInstance();
        if (var4.length > 1 && var4[0].equalsIgnoreCase("give")) {
            Player var12 = Bukkit.getPlayer(var4[1]);
            if (var12 == null) {
                var1.sendMessage(ChatColor.RED + "The player is not online!");
            } else {
                var1.sendMessage(ChatColor.YELLOW + "Giving spawnitems to " + var12.getName());
                var5.practiceUtils.giveSpawnItems(var12);
            }
        } else if (var1 instanceof Player) {
            Player var6 = (Player) var1;
            if (var4.length == 0) {
                var6.sendMessage(
                        ChatColor.GOLD
                                + "/spawnitem create <name> <command> - (Hold the item in your hand in the slot)");
                var6.sendMessage(
                        ChatColor.GOLD
                                + "/spawnitem move <name> - (Moves the spawnitem to the slot of your hand)");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem party <name>");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem partyOwner <name>");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem permission <name> <permission>");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem rename <name> <new item name>");
                var6.sendMessage(
                        ChatColor.GOLD
                                + "/spawnitem material <name> - (Hold an item in your hand)");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem queue <name>");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem delete <name>");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem give <player>");
                var6.sendMessage(ChatColor.GOLD + "/spawnitem list");
            } else if (var4[0].equalsIgnoreCase("delete")) {
                if (var4.length > 1) {
                    SpawnItem var7 = null;
                    for (SpawnItem var9 : var5.spawnItems) {
                        if (var9.getName().equals(var4[1].toLowerCase())) {
                            var7 = var9;
                        }
                    }
                    if (var7 == null) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.spawnItems.remove(var7);
                        var5.getFileManager().saveSpawnItems();
                        var6.sendMessage(ChatColor.YELLOW + "Deleted a spawn item!");
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem delete <name>");
                }
            } else if (var4[0].equalsIgnoreCase("party")) {
                if (var4.length > 1) {
                    boolean var13 = false;
                    for (SpawnItem var32 : var5.spawnItems) {
                        if (var32.getName().equals(var4[1].toLowerCase())) {
                            var13 = true;
                            var32.setParty(!var32.isParty());
                            if (var32.isParty()) {
                                var6.sendMessage(
                                        ChatColor.GOLD
                                                + var32.getName()
                                                + " is now a party spawn item");
                            } else {
                                var6.sendMessage(
                                        ChatColor.GOLD
                                                + var32.getName()
                                                + " is no longer a party spawn item");
                            }
                        }
                    }
                    if (!var13) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem party <name>");
                }
            } else if (var4[0].equalsIgnoreCase("permission")) {
                if (var4.length > 2) {
                    boolean var14 = false;
                    for (SpawnItem var33 : var5.spawnItems) {
                        if (var33.getName().equals(var4[1].toLowerCase())) {
                            ItemStack var10 = var33.getItem();
                            if (ItemStackUtil.isValid(var10) && var10.hasItemMeta()) {
                                var14 = true;
                                var33.setPermission(var4[2]);
                                var6.sendMessage(
                                        ChatColor.GREEN
                                                + "Permission ("
                                                + var33.getPermission()
                                                + ") set for "
                                                + var33.getName());
                            }
                        }
                    }
                    if (!var14) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem permission <name> <permission>");
                }
            } else if (var4[0].equalsIgnoreCase("rename")) {
                if (var4.length > 2) {
                    boolean var15 = false;
                    for (SpawnItem var34 : var5.spawnItems) {
                        if (var34.getName().equals(var4[1].toLowerCase())) {
                            ItemStack var41 = var34.getItem();
                            if (ItemStackUtil.isValid(var41)) {
                                var15 = true;
                                ItemMeta var11 = var41.getItemMeta();
                                var11.setDisplayName(
                                        CommonUtil.translateColors(var4[2].replace("_", " ")));
                                var41.setItemMeta(var11);
                                var6.sendMessage(
                                        ChatColor.GREEN
                                                + "Renamed a spawnitem. New name: "
                                                + ChatColor.RESET
                                                + var11.getDisplayName());
                            }
                        }
                    }
                    if (!var15) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem rename <name> <new item name>");
                }
            } else if (var4[0].equalsIgnoreCase("move")) {
                if (var4.length > 1) {
                    boolean var16 = false;
                    for (SpawnItem var35 : var5.spawnItems) {
                        if (var35.getName().equals(var4[1].toLowerCase())) {
                            var16 = true;
                            var35.setSlot(var6.getInventory().getHeldItemSlot());
                            var6.sendMessage(ChatColor.GOLD + var35.getName() + " has been moved!");
                        }
                    }
                    if (!var16) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem party <name>");
                }
            } else if (var4[0].equalsIgnoreCase("partyowner")) {
                if (var4.length > 1) {
                    boolean var17 = false;
                    for (SpawnItem var36 : var5.spawnItems) {
                        if (var36.getName().equals(var4[1].toLowerCase())) {
                            var17 = true;
                            var36.setPartyOwnerOnly(!var36.isPartyOwnerOnly());
                            if (var36.isPartyOwnerOnly()) {
                                var6.sendMessage(
                                        ChatColor.GOLD
                                                + var36.getName()
                                                + " is now a party owner spawn item");
                            } else {
                                var6.sendMessage(
                                        ChatColor.GOLD
                                                + var36.getName()
                                                + " is no longer a party owner spawn item");
                            }
                        }
                    }
                    if (!var17) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem partyowner <name>");
                }
            } else if (var4[0].equalsIgnoreCase("queue")) {
                if (var4.length > 1) {
                    boolean var18 = false;
                    for (SpawnItem var37 : var5.spawnItems) {
                        if (var37.getName().equals(var4[1].toLowerCase())) {
                            var18 = true;
                            var37.setQueue(!var37.isQueue());
                            if (var37.isQueue()) {
                                var6.sendMessage(
                                        ChatColor.GOLD + var37.getName() + " is now a queue item");
                            } else {
                                var6.sendMessage(
                                        ChatColor.GOLD
                                                + var37.getName()
                                                + " is no longer a queue item");
                            }
                        }
                    }
                    if (!var18) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem queue <name>");
                }
            } else if (var4[0].equalsIgnoreCase("list")) {
                if (var5.spawnItems.size() == 0) {
                    var6.sendMessage(ChatColor.RED + "There are no spawn items yet.");
                } else {
                    for (SpawnItem var28 : var5.spawnItems) {
                        var6.sendMessage(
                                ChatColor.GOLD + "--------" + var28.getName() + "--------");
                        var6.sendMessage(
                                ChatColor.YELLOW
                                        + "Command: "
                                        + var28.getCommand()
                                        + ", Slot: "
                                        + var28.getSlot()
                                        + ", Item: "
                                        + var28.getItem().getType().toString()
                                        + ", Party: "
                                        + var28.isParty()
                                        + ", Party Owner Only: "
                                        + var28.isPartyOwnerOnly()
                                        + ", Queue: "
                                        + var28.isQueue());
                    }
                }
            } else if (var4[0].equalsIgnoreCase("material")) {
                if (var4.length > 1) {
                    String var20 = ItemStackUtil.getItemTypeName(var6.getItemInHand());
                    if (var20.equals("AIR") || var20.equals("LEGACY_AIR")) {
                        var6.sendMessage(ChatColor.RED + "Hold something in your hand.");
                        return true;
                    }
                    boolean var29 = false;
                    for (SpawnItem var42 : var5.spawnItems) {
                        if (var42.getName().equals(var4[1].toLowerCase())) {
                            var29 = true;
                            if (var42.getItem() == null) {
                                var42.setItem(var6.getItemInHand());
                            } else {
                                ItemMeta var43 = var42.getItem().getItemMeta();
                                var42.setItem(var6.getItemInHand());
                                var42.getItem().setItemMeta(var43);
                            }
                            var6.sendMessage(
                                    ChatColor.GREEN
                                            + "New material set: "
                                            + var42.getItem().getType());
                        }
                    }
                    if (!var29) {
                        var6.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
                    } else {
                        var5.getFileManager().saveSpawnItems();
                    }
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem material <name>");
                }
            } else if (var4[0].equalsIgnoreCase("create")) {
                if (var4.length > 2) {
                    String var21 = ItemStackUtil.getItemTypeName(var6.getItemInHand());
                    if (var21.equals("AIR") || var21.equals("LEGACY_AIR")) {
                        var6.sendMessage(ChatColor.RED + "Hold something in your hand.");
                        return true;
                    }
                    for (SpawnItem var39 : var5.spawnItems) {
                        if (var39.getName().equalsIgnoreCase(var4[1])) {
                            var6.sendMessage(ChatColor.RED + "That spawnitem already exists!");
                            return true;
                        }
                    }
                    String var31 = var4[2].replace("_", " ");
                    SpawnItem var40 = new SpawnItem(var6, var4[1].toLowerCase(), var31);
                    var5.spawnItems.add(var40);
                    var6.sendMessage(ChatColor.YELLOW + "Created a new spawn item.");
                    var5.getFileManager().saveSpawnItems();
                } else {
                    var6.sendMessage(ChatColor.GOLD + "/spawnitem create <name> <command>");
                }
            }
            if (var4.length > 0 && !var4[0].equalsIgnoreCase("list")) {
                var6.sendMessage(ChatColor.GRAY + "Giving you the new spawnitems...");
                var5.practiceUtils.giveSpawnItems(var6);
            }
        }
        return true;
    }

    public List<String> onTabComplete(
            CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length == 2) {
            List<String> var5 =
                    StrikePractice.getInstance().spawnItems.stream()
                            .map(SpawnItem::getName)
                            .collect(Collectors.toList());
            var5.removeIf(var1x -> !var1x.toLowerCase().contains(var4[1].toLowerCase()));
            var5.sort(new ContainsComparator(var4[1]));
            return var5;
        } else {
            return null;
        }
    }
}
