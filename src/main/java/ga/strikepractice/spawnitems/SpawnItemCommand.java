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
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        StrikePractice plugin = StrikePractice.getInstance();
        if (args.length > 1 && args[0].equalsIgnoreCase("give")) {
            Player player = Bukkit.getPlayer(args[1]);
            if (player == null) {
                sender.sendMessage(ChatColor.RED + "The player is not online!");
            } else {
                sender.sendMessage(ChatColor.YELLOW + "Giving spawnitems to " + player.getName());
                plugin.practiceUtils.giveSpawnItems(player);
            }
            return true;
        }
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player) sender;
        if (!shouldRefreshItems(plugin, player, args)) {
            return true;
        }
        if (args.length > 0 && !args[0].equalsIgnoreCase("list")) {
            player.sendMessage(ChatColor.GRAY + "Giving you the new spawnitems...");
            plugin.practiceUtils.giveSpawnItems(player);
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 2) {
            return null;
        }

        List<String> lines = StrikePractice.getInstance().spawnItems.stream()
                .map(SpawnItem::getName).collect(Collectors.toList());
        lines.removeIf(suggestion -> !suggestion.toLowerCase().contains(args[1].toLowerCase()));
        lines.sort(new ContainsComparator(args[1]));
        return lines;
    }

    private boolean showHelp(StrikePractice plugin, Player player, String[] args) {
        player.sendMessage(ChatColor.GOLD
                + "/spawnitem create <name> <command> - (Hold the item in your hand in the slot)");
        player.sendMessage(ChatColor.GOLD
                + "/spawnitem move <name> - (Moves the spawnitem to the slot of your hand)");
        player.sendMessage(ChatColor.GOLD + "/spawnitem party <name>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem partyOwner <name>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem permission <name> <permission>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem rename <name> <new item name>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem material <name> - (Hold an item in your hand)");
        player.sendMessage(ChatColor.GOLD + "/spawnitem queue <name>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem delete <name>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem give <player>");
        player.sendMessage(ChatColor.GOLD + "/spawnitem list");
        return true;
    }

    private boolean deleteItem(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 1) {
            SpawnItem spawnItem = null;
            for (SpawnItem currentSpawnItem : plugin.spawnItems) {
                if (currentSpawnItem.getName().equals(args[1].toLowerCase())) {
                    spawnItem = currentSpawnItem;
                }
            }
            if (spawnItem == null) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.spawnItems.remove(spawnItem);
                plugin.getFileManager().saveSpawnItems();
                player.sendMessage(ChatColor.YELLOW + "Deleted a spawn item!");
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem delete <name>");
        }
        return true;
    }

    private boolean toggleParty(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 1) {
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    matched = true;
                    spawnItem.setParty(!spawnItem.isParty());
                    if (spawnItem.isParty()) {
                        player.sendMessage(ChatColor.GOLD + spawnItem.getName() + " is now a party spawn item");
                    } else {
                        player.sendMessage(ChatColor.GOLD + spawnItem.getName()
                                + " is no longer a party spawn item");
                    }
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem party <name>");
        }
        return true;
    }

    private boolean setPermission(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 2) {
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    ItemStack item = spawnItem.getItem();
                    if (ItemStackUtil.isValid(item) && item.hasItemMeta()) {
                        matched = true;
                        spawnItem.setPermission(args[2]);
                        player.sendMessage(ChatColor.GREEN + "Permission (" + spawnItem.getPermission()
                                + ") set for " + spawnItem.getName());
                    }
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem permission <name> <permission>");
        }
        return true;
    }

    private boolean renameItem(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 2) {
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    ItemStack item = spawnItem.getItem();
                    if (ItemStackUtil.isValid(item)) {
                        matched = true;
                        ItemMeta meta = item.getItemMeta();
                        meta.setDisplayName(CommonUtil.translateColors(args[2].replace("_", " ")));
                        item.setItemMeta(meta);
                        player.sendMessage(ChatColor.GREEN + "Renamed a spawnitem. New name: "
                                + ChatColor.RESET + meta.getDisplayName());
                    }
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem rename <name> <new item name>");
        }
        return true;
    }

    private boolean moveItem(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 1) {
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    matched = true;
                    spawnItem.setSlot(player.getInventory().getHeldItemSlot());
                    player.sendMessage(ChatColor.GOLD + spawnItem.getName() + " has been moved!");
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem party <name>");
        }
        return true;
    }

    private boolean togglePartyOwner(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 1) {
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    matched = true;
                    spawnItem.setPartyOwnerOnly(!spawnItem.isPartyOwnerOnly());
                    if (spawnItem.isPartyOwnerOnly()) {
                        player.sendMessage(ChatColor.GOLD + spawnItem.getName()
                                + " is now a party owner spawn item");
                    } else {
                        player.sendMessage(ChatColor.GOLD + spawnItem.getName()
                                + " is no longer a party owner spawn item");
                    }
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem partyowner <name>");
        }
        return true;
    }

    private boolean toggleQueue(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 1) {
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    matched = true;
                    spawnItem.setQueue(!spawnItem.isQueue());
                    if (spawnItem.isQueue()) {
                        player.sendMessage(ChatColor.GOLD + spawnItem.getName() + " is now a queue item");
                    } else {
                        player.sendMessage(ChatColor.GOLD + spawnItem.getName() + " is no longer a queue item");
                    }
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem queue <name>");
        }
        return true;
    }

    private boolean listItems(StrikePractice plugin, Player player, String[] args) {
        if (plugin.spawnItems.size() == 0) {
            player.sendMessage(ChatColor.RED + "There are no spawn items yet.");
        } else {
            for (SpawnItem spawnItem : plugin.spawnItems) {
                player.sendMessage(ChatColor.GOLD + "--------" + spawnItem.getName() + "--------");
                player.sendMessage(ChatColor.YELLOW + "Command: " + spawnItem.getCommand() + ", Slot: "
                        + spawnItem.getSlot() + ", Item: " + spawnItem.getItem().getType().toString()
                        + ", Party: " + spawnItem.isParty() + ", Party Owner Only: "
                        + spawnItem.isPartyOwnerOnly() + ", Queue: " + spawnItem.isQueue());
            }
        }
        return true;
    }

    private boolean changeMaterial(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 1) {
            String itemType = ItemStackUtil.getItemTypeName(player.getItemInHand());
            if (itemType.equals("AIR") || itemType.equals("LEGACY_AIR")) {
                player.sendMessage(ChatColor.RED + "Hold something in your hand.");
                return false;
            }
            boolean matched = false;
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equals(args[1].toLowerCase())) {
                    matched = true;
                    if (spawnItem.getItem() == null) {
                        spawnItem.setItem(player.getItemInHand());
                    } else {
                        ItemMeta meta = spawnItem.getItem().getItemMeta();
                        spawnItem.setItem(player.getItemInHand());
                        spawnItem.getItem().setItemMeta(meta);
                    }
                    player.sendMessage(ChatColor.GREEN + "New material set: " + spawnItem.getItem().getType());
                }
            }
            if (!matched) {
                player.sendMessage(ChatColor.RED + "Sorry, couldn't find that spawn item!");
            } else {
                plugin.getFileManager().saveSpawnItems();
            }
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem material <name>");
        }
        return true;
    }

    private boolean createItem(StrikePractice plugin, Player player, String[] args) {
        if (args.length > 2) {
            String itemType = ItemStackUtil.getItemTypeName(player.getItemInHand());
            if (itemType.equals("AIR") || itemType.equals("LEGACY_AIR")) {
                player.sendMessage(ChatColor.RED + "Hold something in your hand.");
                return false;
            }
            for (SpawnItem spawnItem : plugin.spawnItems) {
                if (spawnItem.getName().equalsIgnoreCase(args[1])) {
                    player.sendMessage(ChatColor.RED + "That spawnitem already exists!");
                    return false;
                }
            }
            String displayName = args[2].replace("_", " ");
            SpawnItem spawnItem = new SpawnItem(player, args[1].toLowerCase(), displayName);
            plugin.spawnItems.add(spawnItem);
            player.sendMessage(ChatColor.YELLOW + "Created a new spawn item.");
            plugin.getFileManager().saveSpawnItems();
        } else {
            player.sendMessage(ChatColor.GOLD + "/spawnitem create <name> <command>");
        }
        return true;
    }

    private boolean shouldRefreshItems(StrikePractice plugin, Player player, String[] args) {
        if (args.length == 0) {
            return showHelp(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("delete")) {
            return deleteItem(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("party")) {
            return toggleParty(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("permission")) {
            return setPermission(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("rename")) {
            return renameItem(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("move")) {
            return moveItem(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("partyowner")) {
            return togglePartyOwner(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("queue")) {
            return toggleQueue(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("list")) {
            return listItems(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("material")) {
            return changeMaterial(plugin, player, args);
        }
        if (args[0].equalsIgnoreCase("create")) {
            return createItem(plugin, player, args);
        }
        return true;
    }
}
