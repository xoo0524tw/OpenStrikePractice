package ga.strikepractice;

import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.flatfile.FlatFileDatabaseQuerier;
import ga.strikepractice.data.flatfile.PlayerDataFile;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.EloChange;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.knockback.KnockbackValues;
import ga.strikepractice.language.LanguageManager;
import ga.strikepractice.misc.GoldenHeads;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.placeholders.PlaceholderCommand;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.scoreboard.ScoreboardManager;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.Stats;
import ga.strikepractice.stats.TopStatsCache;
import ga.strikepractice.update.SpigotChecker;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.FormatUtils;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

public class StrikePracticeCommand implements CommandExecutor, Listener {
    private final StrikePractice plugin;

    public StrikePracticeCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(final CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 2 && sender instanceof Player && args[0].equalsIgnoreCase("ffabot")) {
            Player player = (Player) sender;
            Fight fight = AbstractFight.getCurrentFight(player);
            if (fight instanceof FFAFight) {
                sender.sendMessage("Spawning...");
                CitizensNPC citizensNPC = new CitizensNPC("Botti", "Botti", fight.getArena().getLoc2());
                citizensNPC.startCombatTask(Collections.singletonList(player.getUniqueId()),
                        fight, CitizensNPC.Difficulty.HARD, StrikePractice.getAPI().getKit(args[1]));
            } else {
                sender.sendMessage("You're not in a ffa fight");
            }
        }
        if (args.length == 1) {
            return handleSingleArgument(sender, args);
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("flat") && sender instanceof Player) {
            Player player = (Player) sender;
            int size = Integer.parseInt(args[1]);
            Location location = player.getLocation();
            int offset = -size / 2;
            Material material = args.length > 2 && Material.getMaterial(args[2].toUpperCase()) != null
                    ? Material.getMaterial(args[2].toUpperCase()) : Material.GLASS;
            for (int index = 0; index < size; index++) {
                for (int i = 0; i < size; i++) {
                    location.clone().add(offset + index, 0.0, offset + i).getBlock().setType(material);
                }
            }
            sender.sendMessage(ChatColor.GREEN + "Done!");
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("getconfig")) {
            Object configuration = this.plugin.getConfiguration().get(args[1]);
            if (configuration == null) {
                sender.sendMessage(ChatColor.RED + "Config path not found: " + args[1]);
            } else {
                sender.sendMessage(ChatColor.YELLOW + args[1] + ": " + ChatColor.GOLD + configuration);
            }
            return true;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("setconfig")) {
            Serializable serializable = args[2];
            try {
                serializable = Boolean.parseBoolean(args[2]);
            } catch (Exception ignored) {
            }
            try {
                serializable = Double.parseDouble(args[2]);
            } catch (Exception ignored) {
            }
            this.plugin.getConfiguration().set(args[1], serializable);
            this.plugin.saveConfig();
            sender.sendMessage(ChatColor.YELLOW + "Config updated:");
            sender.sendMessage(args[1] + ": " + args[2]);
            return true;
        }
        if (args.length > 1 && (args[0].equalsIgnoreCase("placeholder") || args[0].equalsIgnoreCase("ph"))) {
            StringBuilder builder = new StringBuilder();
            for (int index = 1; index < args.length; index++) {
                builder.append(args[index]);
            }
            sender.sendMessage(this.plugin.getPlaceholders().replacePlaceholders(
                    sender instanceof Player ? (Player) sender : null, builder.toString(), "", true));
            return true;
        }
        if (args.length > 1 && args[0].equalsIgnoreCase("resetelo")) {
            return resetKitElo(sender, args);
        }
        if (args.length > 1 && args[0].equalsIgnoreCase("resetstats")) {
            return resetPlayerStats(sender, args);
        }
        if (args.length > 1 && sender instanceof Player) {
            if (args[0].equalsIgnoreCase("rename") || args[0].equalsIgnoreCase("renamehand")) {
                Player player = (Player) sender;
                ItemStack heldItem = player.getItemInHand();
                if (!ItemStackUtil.isValid(heldItem)) {
                    sender.sendMessage(ChatColor.RED + "Hold something in your hand.");
                    return true;
                }
                ItemStack itemInHand = player.getItemInHand();
                ItemMeta meta = itemInHand.getItemMeta();
                meta.setDisplayName(CommonUtil.translateColors(args[1].replace("_", " ")));
                itemInHand.setItemMeta(meta);
                player.getInventory().setItemInHand(itemInHand);
                player.updateInventory();
                sender.sendMessage(ChatColor.GOLD + "The item in your hand has been renamed!");
                return true;
            }
            if (args[0].toLowerCase().contains("airhorizontal")) {
                if (this.plugin.getKnockbackManager() == null) {
                    sender.sendMessage(ChatColor.RED + "Knockback is not enabled in the config!");
                    return true;
                }
                double airHorizontal;
                try {
                    airHorizontal = Double.parseDouble(args[1]);
                } catch (IllegalArgumentException ignored) {
                    sender.sendMessage(ChatColor.RED + "That's not a number!");
                    return true;
                }
                KnockbackValues knockbackValues = this.plugin.getKnockbackManager()
                        .getKnockback(args[0].replace("airhorizontal", ""));
                knockbackValues.setAirHorizontal(airHorizontal);
                knockbackValues.save();
                sender.sendMessage(ChatColor.GREEN + "KB set: " + airHorizontal);
                return true;
            }
            if (args[0].toLowerCase().contains("airvertical")) {
                if (this.plugin.getKnockbackManager() == null) {
                    sender.sendMessage(ChatColor.RED + "Knockback is not enabled in the config!");
                    return true;
                }
                double airVertical;
                try {
                    airVertical = Double.parseDouble(args[1]);
                } catch (IllegalArgumentException ignored) {
                    sender.sendMessage(ChatColor.RED + "That's not a number!");
                    return true;
                }
                KnockbackValues knockbackValues = this.plugin.getKnockbackManager()
                        .getKnockback(args[0].replace("airvertical", ""));
                knockbackValues.setAirVertical(airVertical);
                knockbackValues.save();
                sender.sendMessage(ChatColor.GREEN + "KB set: " + airVertical);
                return true;
            }
            if (args[0].toLowerCase().contains("horizontal")) {
                if (this.plugin.getKnockbackManager() == null) {
                    sender.sendMessage(ChatColor.RED + "Knockback is not enabled in the config!");
                    return true;
                }
                double horizontal;
                try {
                    horizontal = Double.parseDouble(args[1]);
                } catch (IllegalArgumentException ignored) {
                    sender.sendMessage(ChatColor.RED + "That's not a number!");
                    return true;
                }
                KnockbackValues knockbackValues = this.plugin.getKnockbackManager()
                        .getKnockback(args[0].replace("horizontal", ""));
                knockbackValues.setHorizontal(horizontal);
                knockbackValues.save();
                sender.sendMessage(ChatColor.GREEN + "KB set: " + horizontal);
                return true;
            }
            if (args[0].toLowerCase().contains("vertical")) {
                if (this.plugin.getKnockbackManager() == null) {
                    sender.sendMessage(ChatColor.RED + "Knockback is not enabled in the config!");
                    return true;
                }
                double vertical;
                try {
                    vertical = Double.parseDouble(args[1]);
                } catch (IllegalArgumentException ignored) {
                    sender.sendMessage(ChatColor.RED + "That's not a number!");
                    return true;
                }
                KnockbackValues knockbackValues = this.plugin.getKnockbackManager()
                        .getKnockback(args[0].replace("vertical", ""));
                knockbackValues.setVertical(vertical);
                knockbackValues.save();
                sender.sendMessage(ChatColor.GREEN + "KB set: " + vertical);
                return true;
            }
            if (args[0].equalsIgnoreCase("onlycombo")) {
                if (this.plugin.getKnockbackManager() == null) {
                    sender.sendMessage(ChatColor.RED + "Knockback is not enabled in the config!");
                    return true;
                }
                this.plugin.getKnockbackManager().setOnlyCombo(!this.plugin.getKnockbackManager().isOnlyCombo());
                this.plugin.getKnockbackManager().save();
                sender.sendMessage(ChatColor.GREEN + "Only-combo: "
                        + this.plugin.getKnockbackManager().isOnlyCombo());
                return true;
            }
            if (args[0].equalsIgnoreCase("addmeta")) {
                String metadataKey = args[1];
                ((Player) sender).setMetadata(metadataKey, new FixedMetadataValue(this.plugin, true));
                sender.sendMessage(ChatColor.GREEN + "Meta added: " + metadataKey);
                return true;
            }
            if (args[0].equalsIgnoreCase("removemeta")) {
                String metadataKey = args[1];
                ((Player) sender).removeMetadata(metadataKey, this.plugin);
                sender.sendMessage(ChatColor.GREEN + "Meta removed: " + metadataKey);
                return true;
            }
            if (args[0].equalsIgnoreCase("config")) {
                String configKey = args[1];
                sender.sendMessage(configKey + ": " + this.plugin.getConfiguration().get(configKey));
                return true;
            }
            if (args[0].equalsIgnoreCase("tempworld")) {
                String worldName = args[1];
                sender.sendMessage(ChatColor.RED + "Creating a temporary world: " + worldName);
                World world = new WorldCreator(worldName).createWorld();
                sender.sendMessage(ChatColor.RED + "The world will be deleted when the plugin is disabled!");
                ((Player) sender).teleport(world.getSpawnLocation().add(0.0, 5.0, 0.0));
                return true;
            }
            if (args[0].equalsIgnoreCase("cancel")) {
                Player player = Bukkit.getPlayer(args[1]);
                if (player == null) {
                    sender.sendMessage(ChatColor.RED + "The player is not online!");
                    return true;
                }
                Fight fight = AbstractFight.getCurrentFight(player);
                if (fight == null) {
                    sender.sendMessage(ChatColor.RED + "The player is not in a match.");
                    return true;
                }
                String message = "";
                for (int index = 2; index < args.length; index++) {
                    message = message + " " + args[index];
                }
                sender.sendMessage(ChatColor.RED + "Cancelling " + player.getName() + "'s fight.");
                fight.forceEnd(message.length() == 0 ? ChatColor.RED + "The fight was forced to end!"
                        : CommonUtil.translateColors(message));
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                        onlinePlayer.sendMessage(ChatColor.RED + sender.getName() + " cancelled "
                                + player.getName() + "'s fight" + (message.length() > 0 ? ": " + message : "."));
                    }
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("world")) {
                World world = null;
                for (World currentWorld : Bukkit.getWorlds()) {
                    if (currentWorld.getName().equalsIgnoreCase(args[1])) {
                        world = currentWorld;
                    }
                }
                if (world == null) {
                    sender.sendMessage(ChatColor.RED + "Invalid world!");
                } else {
                    ((Player) sender).teleport(world.getSpawnLocation().add(0.0, 5.0, 0.0));
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("speed")) {
                try {
                    double amount = Integer.parseInt(args[1]);
                    ((Player) sender).setWalkSpeed((float) (amount / 10.0));
                    ((Player) sender).setFlySpeed((float) (amount / 10.0));
                } catch (IllegalArgumentException ignored) {
                    sender.sendMessage(ChatColor.YELLOW + "/strikepractice speed <1-10>");
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("info")) {
                this.teleportToWorld((Player) sender, args[1]);
                return true;
            }
        }
        if (args.length == 3) {
            if (args[0].equalsIgnoreCase("stackarenas")) {
                World world = Bukkit.getWorld(args[1]);
                if (world == null) {
                    sender.sendMessage(ChatColor.RED + "That world doesn't exist.");
                } else if (world.getPlayers().size() > 0) {
                    sender.sendMessage(ChatColor.RED + "Could not unload! The world still has players.");
                } else {
                    String kitName = args[2];
                    sender.sendMessage(ChatColor.BLUE + "Creating the world "
                            + kitName + " and stacking arenas in the world " + kitName);
                    this.plugin.getWorldManager().copyWorld(world, kitName);
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("rollbackelo") || args[0].equalsIgnoreCase("revive")
                    || args[0].equalsIgnoreCase("reviveelo")) {
                return restoreElo(sender, args);
            }
        }
        return showHelp(sender);
    }

    public void teleportToWorld(Player player, String worldName) {
        Player targetPlayer = Bukkit.getPlayer(worldName);
        if (targetPlayer != null) {
            this.sendPlayerStats(player, targetPlayer);
        } else {
            Scheduler.runAsync(() -> {
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(worldName);
                Scheduler.runSync(() -> {
                    if (player != null) {
                        if (offlinePlayer.hasPlayedBefore()) {
                            this.sendPlayerStats(player, offlinePlayer);
                        } else {
                            player.sendMessage(ChatColor.RED + "That player has not played on this server!");
                        }
                    }
                });
            });
        }
    }

    private void sendPlayerStats(Player player, OfflinePlayer offlinePlayer) {
        String name = offlinePlayer.getName();
        UUID playerId = offlinePlayer.getUniqueId();
        Inventory inventory = Bukkit.createInventory(new StrikePracticeCommand.InventoryHolderImpl(playerId),
                27, ChatColor.RED + "SP Info: " + name);
        PlayerDataFile playerDataFile = new PlayerDataFile(this.plugin, playerId, false);
        YamlConfiguration config = playerDataFile.getConfig();
        inventory.setItem(4, ItemStackUtil.createItem(Material.SKULL_ITEM,
                ChatColor.BLUE + "Name: " + name, (byte) 3, ChatColor.GRAY + "UUID: " + playerId.toString()));
        inventory.setItem(1, ItemStackUtil.createItem(Material.BOOK_AND_QUILL, config == null
                ? ChatColor.RED + "Data file exists: false" : ChatColor.YELLOW + "Data file exists: true"));
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm");
        inventory.setItem(7, ItemStackUtil.createItem(Material.COMPASS, ChatColor.BLUE + "Played",
                (byte) 0, Arrays.asList(ChatColor.GRAY + "First played: "
                + simpleDateFormat.format(offlinePlayer.getFirstPlayed()),
                ChatColor.GRAY + "Last played: " + simpleDateFormat.format(offlinePlayer.getLastPlayed()))));
        if (config != null) {
            BattleKit customKit = this.plugin.getPlayerKitsHandler().loadPlayerKits(playerId, playerDataFile)
                    .getCustomKit();
            inventory.setItem(10, ItemStackUtil.createItem(customKit.getIcon().getType(), customKit.getName(),
                    (byte) 0, Arrays.asList(ChatColor.RED + "Click to preview the player's custom kit.",
                    ChatColor.RED + "Middle click to delete the player's custom kit.")));
            if (!offlinePlayer.isOnline()) {
                inventory.setItem(16, ItemStackUtil.createItem(Material.PAPER,
                        ChatColor.BLUE + "Language: " + (config.get("language") == null
                        ? LanguageManager.getDefaultLanguage(null) : config.getString("language"))));
            }
        }
        if (offlinePlayer.isOnline()) {
            Player targetPlayer = (Player) offlinePlayer;
            inventory.setItem(16, ItemStackUtil.createItem(Material.PAPER, ChatColor.BLUE + "Language: "
                    + PlayerSettings.getPlayerSettings(targetPlayer.getUniqueId()).getLanguage()));
            Fight fight = AbstractFight.getCurrentFight(targetPlayer);
            if (fight != null) {
                inventory.setItem(19, ItemStackUtil.createItem(Material.DIAMOND_SWORD,
                        ChatColor.BLUE + "In Fight: true", (byte) 0,
                        ChatColor.RED + "Click to teleport to the fight arena (Arena: "
                        + (fight.getArena() == null ? "unknown arena" : fight.getArena().getName()) + ")"));
            } else {
                inventory.setItem(19,
                        ItemStackUtil.createItem(Material.DIAMOND_SWORD, ChatColor.BLUE + "In Fight: false"));
            }
            inventory.setItem(22, ItemStackUtil.createItem(Material.FEATHER, ChatColor.BLUE + "Gamemode and flying",
                    (byte) 0, Arrays.asList(ChatColor.GRAY + "Gamemode: " + targetPlayer.getGameMode(),
                    ChatColor.GRAY + "Flying: " + targetPlayer.isFlying(),
                    ChatColor.GRAY + "Allow Flight: " + targetPlayer.getAllowFlight())));
            Fight currentFight = AbstractFight.getCurrentFight(targetPlayer);
            String opponentName = "n/a";
            if (currentFight instanceof Duel) {
                Duel duel = (Duel) currentFight;
                if (duel.getP1().equals(targetPlayer.getName())) {
                    opponentName = duel.getP2();
                } else if (duel.getP2().equals(targetPlayer.getName())) {
                    opponentName = duel.getP1();
                }
            }
            inventory.setItem(13, ItemStackUtil.createItem(Material.ENCHANTED_BOOK,
                    ChatColor.BLUE + "StrikePractice Info:", (byte) 0, Arrays.asList(ChatColor.GRAY
                    + "Spectator: " + this.plugin.getSpectatorHandler().isSpectator(targetPlayer), ChatColor.GRAY
                    + "Max no damage ticks: " + targetPlayer.getMaximumNoDamageTicks() + " - No damage ticks: "
                    + targetPlayer.getNoDamageTicks() + " - Kit: " + (BattleKit.getCurrentKit(targetPlayer) == null
                    ? "n/a" : BattleKit.getCurrentKit(targetPlayer).getName()),
            ChatColor.GRAY + "In event: " + PvPEvent.getEventString(targetPlayer),
                    ChatColor.GRAY + "1v1 Opponent: " + opponentName)));
            Party party = Party.getParty(targetPlayer);
            if (party != null) {
                inventory.setItem(25, ItemStackUtil.createItem(Material.EYE_OF_ENDER,
                        ChatColor.BLUE + "In Party: true", (byte) 0,
                        Arrays.asList(ChatColor.YELLOW + "Owner: " + party.getOwner(),
                        ChatColor.GRAY + "Members: " + party.getMembersNames().size(),
                        ChatColor.GRAY + "In Fight: " + party.isInFight(), ChatColor.RED + "Click to disband")));
            } else {
                inventory.setItem(25,
                        ItemStackUtil.createItem(Material.EYE_OF_ENDER, ChatColor.BLUE + "In Party: false"));
            }
        }
        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getCurrentItem() != null && event.getWhoClicked() instanceof Player
                && event.getInventory() != null && event.getClickedInventory() != null
                && PermissionsManager.hasPermission(event.getWhoClicked(), Permission.ADMIN))) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        if (event.getClickedInventory().getHolder() != null && event.getClickedInventory().getHolder()
                instanceof StrikePracticeCommand.InventoryHolderImpl && event.getView().getTitle() != null
                && event.getView().getTitle().startsWith(ChatColor.RED + "SP Info: ")) {
            event.setCancelled(true);
            UUID playerId = ((StrikePracticeCommand.InventoryHolderImpl) event.getClickedInventory().getHolder())
                    .getUUID();
            if (clickedItem == null || clickedItem.getItemMeta() == null
                    || clickedItem.getItemMeta().getLore() == null) {
                return;
            }
            if (event.getSlot() == 25 && !clickedItem.getItemMeta().getLore().isEmpty()) {
                String name = Bukkit.getServer().getOfflinePlayer(playerId).getName();
                Inventory inventory = Bukkit.createInventory(null, 27, "Disband party: " + name);
                inventory.setItem(11, ItemStackUtil.createItem(Material.WOOL,
                        ChatColor.DARK_RED + "Disband " + name + " 's party.", (byte) 14));
                inventory.setItem(15,
                        ItemStackUtil.createItem(Material.WOOL, ChatColor.DARK_RED + "Cancel", (byte) 5));
                whoClicked.closeInventory();
                whoClicked.openInventory(inventory);
            } else if (event.getSlot() == 19) {
                Player player = Bukkit.getPlayer(playerId);
                if (player == null) {
                    whoClicked.closeInventory();
                    whoClicked.sendMessage(ChatColor.RED + "The player is no longer online!");
                    return;
                }
                Fight fight = AbstractFight.getCurrentFight(player);
                if (fight == null) {
                    this.plugin.sendMessage(whoClicked, "player-left-fight");
                    return;
                }
                if (fight.getArena() != null && fight.getArena().getCenter() != null
                        && Bukkit.getWorld(fight.getArena().getCenter().getWorld().getName()) != null) {
                    whoClicked.closeInventory();
                    whoClicked.sendMessage(ChatColor.GRAY + "Teleporting...");
                    Teleporter.teleport(whoClicked, fight.getArena().getCenter());
                } else {
                    whoClicked.sendMessage(ChatColor.RED + "Invalid arena!");
                }
            } else if (event.getSlot() == 10) {
                if (event.getClick().equals(ClickType.MIDDLE)) {
                    String name = Bukkit.getServer().getOfflinePlayer(playerId).getName();
                    Inventory inventory = Bukkit.createInventory(null, 27, "Delete kit: " + name);
                    inventory.setItem(11, ItemStackUtil.createItem(Material.WOOL,
                            ChatColor.DARK_RED + "Delete " + name + " 's custom kit.", (byte) 14));
                    inventory.setItem(15,
                            ItemStackUtil.createItem(Material.WOOL, ChatColor.DARK_RED + "Cancel", (byte) 5));
                    whoClicked.closeInventory();
                    whoClicked.openInventory(inventory);
                } else {
                    Player player = Bukkit.getPlayer(playerId);
                    if (player != null) {
                        KitPreview.openPreview(whoClicked, this.plugin.getPlayerKitsHandler()
                                .getPlayerKits(player).getCustomKit(), this.plugin);
                    } else {
                        PlayerDataFile playerDataFile = new PlayerDataFile(this.plugin, playerId, false);
                        YamlConfiguration config = playerDataFile.getConfig();
                        if (config == null) {
                            return;
                        }

                        BattleKit customKit = this.plugin.getPlayerKitsHandler()
                                .loadPlayerKits(playerId, playerDataFile).getCustomKit();
                        KitPreview.openPreview(whoClicked, customKit, this.plugin);
                    }
                }
            }
        } else if (event.getView().getTitle().startsWith("Disband party: ")) {
            if (clickedItem.getDurability() == 5) {
                whoClicked.closeInventory();
            } else if (clickedItem.getDurability() == 14) {
                String partyOwnerName = event.getView().getTitle().replace("Disband party: ", "");
                Player player = Bukkit.getPlayer(partyOwnerName);
                if (player == null) {
                    whoClicked.sendMessage(ChatColor.RED + "Player not found!");
                } else {
                    Party party = Party.getParty(player);
                    if (party == null) {
                        whoClicked.sendMessage(ChatColor.RED + "That player doesn't have a party anymore.");
                    } else {
                        for (String playerName : party.getMembersNames()) {
                            Player targetPlayer = Bukkit.getPlayer(playerName);
                            this.plugin.sendMessage(targetPlayer, "party-was-deleted");
                        }
                        party.disbandParty();
                        whoClicked.sendMessage(ChatColor.BLUE + "The party was disbanded!");
                    }
                }
                whoClicked.closeInventory();
            }
        } else if (event.getView().getTitle().startsWith("Delete kit: ")) {
            UUID playerId = Bukkit.getOfflinePlayer(event.getView().getTitle().replace("Delete kit: ", ""))
                    .getUniqueId();
            if (clickedItem.getDurability() == 5) {
                whoClicked.closeInventory();
            } else if (clickedItem.getDurability() == 14) {
                PlayerDataFile playerDataFile = new PlayerDataFile(this.plugin, playerId, false);
                YamlConfiguration config = playerDataFile.getConfig();
                if (config == null) {
                    return;
                }

                Player player = Bukkit.getPlayer(playerId);
                if (player != null) {
                    this.plugin.getPlayerKitsHandler()
                            .setCustomKitMeta(player, this.plugin.getPlayerKitsHandler().getDefaultKit());
                }
                config.set("kit", this.plugin.getPlayerKitsHandler().getDefaultKit());
                Bukkit.getLogger().info(whoClicked.getName() + " has reset the custom kit of the uuid " + playerId);
                whoClicked.sendMessage(ChatColor.RED + "You have reset the player's custom kit!");
                whoClicked.closeInventory();
            }
        }
    }

    static class InventoryHolderImpl implements InventoryHolder {
        private final UUID uuid;

        public InventoryHolderImpl(UUID uuid) {
            this.uuid = uuid;
        }

        public UUID getUUID() {
            return this.uuid;
        }

        public Inventory getInventory() {
            return null;
        }
    }

    private boolean setLobby(final CommandSender sender) {
        this.plugin.getConfiguration()
                .set("lobby", new SerializableLocation(((Player) sender).getLocation()).toString());
        this.plugin.saveConfig();
        this.plugin.practiceUtils.updateLobby();
        sender.sendMessage(ChatColor.GOLD + "You have set the new lobby!");
        String playerSpawnHiderSpawnCorner1 =
                this.plugin.getConfiguration().getString("player-spawn-hider.spawn-corner1");
        String playerSpawnHiderSpawnCorner2 =
                this.plugin.getConfiguration().getString("player-spawn-hider.spawn-corner2");
        if (playerSpawnHiderSpawnCorner1 == null) {
            this.plugin.getConfiguration().set("player-spawn-hider.spawn-corner1", new SerializableLocation(
                    this.plugin.practiceUtils.getLobby().clone().add(100.0, 100.0, 100.0)).toString());
            this.plugin.saveConfig();
        }
        if (playerSpawnHiderSpawnCorner2 == null) {
            this.plugin.getConfiguration().set("player-spawn-hider.spawn-corner2", new SerializableLocation(
                    this.plugin.practiceUtils.getLobby().clone().add(-100.0, -100.0, -100.0)).toString());
            this.plugin.saveConfig();
        }
        return true;
    }

    private boolean convertToMySql(final CommandSender sender) {
        if (!this.plugin.isMySQL || !this.plugin.mySQL.connected) {
            sender.sendMessage(ChatColor.RED + "MySQL must be enabled and working to use that command!");
            return true;
        }
        final Location location = sender instanceof Player ? ((Entity) sender).getLocation() : null;
        if (sender instanceof Player) {
            sender.sendMessage(ChatColor.RED + "Move to cancel! Starting convertion in 5 seconds!");
        } else {
            sender.sendMessage(ChatColor.RED
                    + "Starting convertion in 5 seconds. Stop the server immediately to cancel!");
        }
        (new BukkitRunnable() {
            public void run() {
                if (sender == null) {
                    return;
                }

                if (location == null || location.distance(((Player) sender).getLocation()) < 1.0) {
                    sender.sendMessage(StrikePracticeCommand.this.plugin.getPrefix()
                            + ChatColor.RED + "Convertion starting... You may disconnect from the server now.");
                    (new BukkitRunnable() {
                        public void run() {
                            importPlayerFiles(sender);
                        }
                    }).runTaskAsynchronously(StrikePracticeCommand.this.plugin);
                }
                if (!(sender != null && location != null
                        && location.distance(((Player) sender).getLocation()) > 1.0)) {
                    return;
                }

                sender.sendMessage(StrikePracticeCommand.this.plugin.getPrefix()
                        + ChatColor.RED + "Convertion cancelled because you moved!");
            }
        }).runTaskLater(this.plugin, 100L);
        return true;
    }

    private boolean convertToFlatFiles(final CommandSender sender) {
        if (!this.plugin.isMySQL || !this.plugin.mySQL.connected) {
            sender.sendMessage(ChatColor.RED + "MySQL must be enabled and working to use that command!");
            return true;
        }
        final Location location = sender instanceof Player ? ((Entity) sender).getLocation() : null;
        if (sender instanceof Player) {
            sender.sendMessage(ChatColor.RED + "Move to cancel! Starting convertion in 5 seconds!");
        } else {
            sender.sendMessage(ChatColor.RED
                    + "Starting convertion in 5 seconds. Stop the server immediately to cancel!");
        }
        (new BukkitRunnable() {
            public void run() {
                if (sender == null) {
                    return;
                }

                if (location == null || location.distance(((Player) sender).getLocation()) < 1.0) {
                    sender.sendMessage(StrikePracticeCommand.this.plugin.getPrefix()
                            + ChatColor.RED + "Convertion starting... You may disconnect from the server now.");
                    (new BukkitRunnable() {
                        public void run() {
                            exportPlayerFiles(sender);
                        }
                    }).runTaskAsynchronously(StrikePracticeCommand.this.plugin);
                }
                if (!(sender != null && location != null
                        && !(location.distance(((Player) sender).getLocation()) < 1.0))) {
                    return;
                }

                sender.sendMessage(StrikePracticeCommand.this.plugin.getPrefix()
                        + ChatColor.RED + "Convertion cancelled because you moved!");
            }
        }).runTaskLater(this.plugin, 100L);
        return true;
    }

    private boolean savePlayerData(final CommandSender sender) {
        sender.sendMessage(ChatColor.RED + "Saving player data...");
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            try {
                PlayerSettings.getPlayerSettings(onlinePlayer).save();
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(onlinePlayer.getUniqueId(), false);
                if (stats != null) {
                    stats.save(false);
                }
                this.plugin.getPlayerKitsHandler().getPlayerKits(onlinePlayer).savePlayerKitsToFile();
            } catch (Exception failure) {
                sender.sendMessage(ChatColor.RED + "Error occurred while saving " + onlinePlayer.getName()
                        + "'s data, check console for the error.");
                failure.printStackTrace();
            }
        }
        TopStatsCache.loadTopStats();
        sender.sendMessage(ChatColor.GREEN + "Saving completed!");
        return true;
    }

    private boolean countFights(final CommandSender sender) {
        for (BattleKit kit : this.plugin.kits) {
            sender.sendMessage(ChatColor.BLUE + kit.getFancyName() + ChatColor.BLUE + " (" + kit.getName()
                    + ChatColor.RESET + ChatColor.BLUE + "): " + ChatColor.GREEN
                    + this.plugin.getFileManager().getFightsConfig().getInt(kit.getName()));
        }
        return true;
    }

    private boolean findArena(final CommandSender sender) {
        double closestDistance = 500.0;
        Arena arena = null;
        Arena otherArena = null;
        Location location = ((Entity) sender).getLocation();
        for (Arena currentArena : this.plugin.getArenasManager().getArenas()) {
            if (currentArena.getCenter() != null && currentArena.getLoc1() != null
                    && currentArena.getLoc2() != null) {
                if (currentArena.getCorner1() != null && currentArena.getCorner2() != null
                        && LocationUtil.isInsideRegion(
                        location, currentArena.getCorner1(), currentArena.getCorner2())) {
                    sender.sendMessage(ChatColor.GOLD + "Inside arena corners of " + currentArena.getName());
                }
                if (currentArena.getCenter() != null && currentArena.getCenter()
                        .getWorld().getName().equals(location.getWorld().getName())) {
                    double center = currentArena.getCenter().distance(location);
                    if (center < closestDistance) {
                        closestDistance = center;
                        otherArena = arena;
                        arena = currentArena;
                    }
                }
            } else {
                sender.sendMessage(currentArena.getName() + " is missing pos1, pos2 or the center");
            }
        }
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "Couldn't find any arena...");
        } else {
            sender.sendMessage(ChatColor.GREEN + "Closest arena: " + arena.getName()
                    + ", distance to center: " + FormatUtils.toTwoDecimals(closestDistance));
        }
        if (otherArena != null) {
            double distance = otherArena.getCenter().distance(((Player) sender).getLocation());
            if (distance < 300.0) {
                boolean nearby = distance < 50.0;
                sender.sendMessage((nearby ? ChatColor.RED : ChatColor.GRAY) + "Second closest arena: "
                        + otherArena.getName() + ", distance to center: " + FormatUtils.toTwoDecimals(distance));
            }
        }
        return true;
    }

    private boolean checkUpdate(final CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "Checking for updates.");
        SpigotChecker.checkUpdates(found -> {
            if (found) {
                sender.sendMessage(ChatColor.RED + "Found a new update:");
            } else {
                sender.sendMessage(ChatColor.GREEN + "Didn't find any updates!");
            }
        });
        return true;
    }

    private boolean handleSingleArgument(final CommandSender sender, String[] args) {
        if (args[0].equalsIgnoreCase("reload") || args[0].equalsIgnoreCase("rl")) {
            sender.sendMessage(ChatColor.RED + "" + ChatColor.BOLD
                    + "WARNING! Reloading is not recommended. You might need to relog or/and restart to make all features work again.");
            long now = System.currentTimeMillis();
            Bukkit.getPluginManager().disablePlugin(this.plugin);
            Bukkit.getPluginManager().enablePlugin(this.plugin);
            long startTime = System.currentTimeMillis();
            sender.sendMessage(ChatColor.GOLD + "StrikePractice was reloaded in " + (startTime - now) + " ms.");
            return true;
        }
        if (args[0].equalsIgnoreCase("reloadmessages") || args[0].equalsIgnoreCase("reloadmsgs")) {
            long now = System.currentTimeMillis();
            this.plugin.getFileManager().reloadMessages();
            this.plugin.getFileManager().reloadMisc();
            this.plugin.getFileManager().reloadScoreboard();
            ScoreboardManager.reload(this.plugin);
            long currentTime = System.currentTimeMillis();
            sender.sendMessage(ChatColor.GOLD + "messages.yml, misc.yml and scoreboard.yml reloaded in "
                    + (currentTime - now) + " ms.");
            return true;
        }
        if (args[0].equalsIgnoreCase("arenasworld")) {
            if (sender instanceof Player) {
                sender.sendMessage(ChatColor.GOLD + "Teleporting to the arenas world...");
                ((Player) sender).teleport(new Location(Bukkit.getWorld(StrikePractice.stackArenasWorld),
                        0.0, 10.0, 0.0));
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("debug") || args[0].equalsIgnoreCase("trace")) {
            if (!SPDebugger.getDEBUG()) {
                sender.sendMessage(ChatColor.GREEN
                        + "Debug mode enabled (you will see more messages in the console).");
                SPDebugger.setDEBUG(true);
                if (args[0].equalsIgnoreCase("trace")) {
                    sender.sendMessage(ChatColor.RED
                            + "Trace mode enabled (you will see A LOT of messages in the console).");
                    SPDebugger.setTRACE(true);
                }
            } else {
                sender.sendMessage(ChatColor.RED + "Debug/trace mode disabled.");
                SPDebugger.setDEBUG(false);
                SPDebugger.setTRACE(false);
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("setlobby") && sender instanceof Player) {
            return setLobby(sender);
        }
        if (args[0].equalsIgnoreCase("block") && sender instanceof Player) {
            Player player = (Player) sender;
            player.getLocation().add(0.0, -1.0, 0.0).getBlock().setType(Material.GLASS);
            player.teleport(player.getLocation().getBlock().getLocation().add(0.5, 1.0, 0.5));
            return true;
        }
        if (args[0].equalsIgnoreCase("setediting") && sender instanceof Player) {
            this.plugin.getConfiguration().set("editing-place",
                    new SerializableLocation(((Player) sender).getLocation()).toString());
            this.plugin.saveConfig();
            sender.sendMessage(ChatColor.GOLD + "You have set the new editing place!");
            return true;
        }
        if (args[0].equalsIgnoreCase("savekits")) {
            this.plugin.getFileManager().saveKits();
            sender.sendMessage(ChatColor.GOLD + "Kits have been saved!");
            return true;
        }
        if (args[0].equalsIgnoreCase("placeholders")) {
            new PlaceholderCommand().handle(sender);
            return true;
        }
        if (args[0].equalsIgnoreCase("savearenas")) {
            this.plugin.getArenasManager().saveArenas();
            sender.sendMessage(ChatColor.GOLD + "Arenas have been saved!");
            return true;
        }
        if (args[0].equalsIgnoreCase("savelanguageitems")) {
            this.plugin.getFileManager().saveLanguageItems();
            sender.sendMessage(ChatColor.GOLD + "Languageitems have been saved!");
            return true;
        }
        if (args[0].equalsIgnoreCase("savespawnitems")) {
            this.plugin.getFileManager().saveSpawnItems();
            sender.sendMessage(ChatColor.GOLD + "Spawnitems have been saved!");
            return true;
        }
        if (args[0].equalsIgnoreCase("flatfiletomysql")) {
            return convertToMySql(sender);
        }
        if (args[0].equalsIgnoreCase("mysqltoflatfile")) {
            return convertToFlatFiles(sender);
        }
        if (args[0].equalsIgnoreCase("savedata")) {
            return savePlayerData(sender);
        }
        if (args[0].equalsIgnoreCase("totalfights")) {
            return countFights(sender);
        }
        if (args[0].equalsIgnoreCase("findarena") && sender instanceof Player) {
            return findArena(sender);
        }
        if (args[0].equalsIgnoreCase("spawncorner1")) {
            this.plugin.getConfiguration().set("player-spawn-hider.spawn-corner1",
                    new SerializableLocation(((Player) sender).getLocation()).toString());
            this.plugin.saveConfig();
            sender.sendMessage(ChatColor.BLUE + "Spawncorner1 set!");
            return true;
        }
        if (args[0].equalsIgnoreCase("spawncorner2")) {
            this.plugin.getConfiguration().set("player-spawn-hider.spawn-corner2",
                    new SerializableLocation(((Player) sender).getLocation()).toString());
            this.plugin.saveConfig();
            sender.sendMessage(ChatColor.BLUE + "Spawncorner2 set!");
            return true;
        }
        if (args[0].equalsIgnoreCase("goldenhead")) {
            if (sender instanceof Player) {
                sender.sendMessage(ChatColor.GREEN + "Giving a golden head!");
                ((Player) sender).getInventory().addItem(new ItemStack[] {GoldenHeads.goldenHeadItem()});
            }
            return true;
        }
        if ((args[0].equalsIgnoreCase("position") || args[0].equalsIgnoreCase("pos")
                || args[0].equalsIgnoreCase("loc")) && sender instanceof Player) {
            sender.sendMessage(ChatColor.GOLD + "Current position: " + ChatColor.YELLOW
                    + new SerializableLocation(((Player) sender).getLocation()).toReadableString());
            return true;
        }
        if (args[0].equalsIgnoreCase("update") || args[0].equalsIgnoreCase("checkupdate")) {
            return checkUpdate(sender);
        }
        if (args[0].equalsIgnoreCase("changelog")) {
            sender.sendMessage(ChatColor.RED + "Changelog is no longer built-in.");
            sender.sendMessage(ChatColor.GRAY + "https://www.spigotmc.org/resources/46906/updates");
            return true;
        }
        return true;
    }

    private boolean resetKitElo(final CommandSender sender, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit != null && kit.isElo()) {
            sender.sendMessage(ChatColor.RED + "Resetting stats... This might take a while");
            Scheduler.runAsync(() -> {
                String eloColumn = Stats.eloColumn(kit);
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    DefaultPlayerStats stats = DefaultPlayerStats.getStats(onlinePlayer.getUniqueId());
                    if (stats != null) {
                        Map<String, Integer> playerElos = stats.getPlayerElos();
                        if (playerElos.containsKey(eloColumn)) {
                            playerElos.put(eloColumn, DatabaseManager.startingElo);
                            stats.save(true);
                        }
                    }
                }
                for (OfflinePlayer offlinePlayer : Bukkit.getOfflinePlayers()) {
                    DefaultPlayerStats stats =
                            DefaultPlayerStats.getStats(offlinePlayer.getUniqueId(), false, false);
                    if (stats != null) {
                        Map<String, Integer> playerElos = stats.getPlayerElos();
                        if (playerElos.containsKey(eloColumn)) {
                            playerElos.put(eloColumn, DatabaseManager.startingElo);
                            stats.save(true);
                        }
                    }
                }
                if (sender != null) {
                    sender.sendMessage(ChatColor.GREEN + kit.getName() + "'s elos have been reset.");
                }
                if (Bukkit.getConsoleSender() != sender) {
                    Bukkit.getLogger().info(kit.getName() + "'s elos have been reset by " + sender.getName());
                }
            });
        } else {
            sender.sendMessage(ChatColor.RED + "The kit was not found or is not a ranked kit!");
        }
        return true;
    }

    private boolean resetPlayerStats(final CommandSender sender, String[] args) {
        String scope = args.length > 2 ? args[2] : "all";
        Bukkit.getLogger().info("Logging information while resetting stats:");
        sender.sendMessage(ChatColor.RED + "Loading player profile...");
        if (sender != Bukkit.getConsoleSender()) {
            Bukkit.getLogger().info(ChatColor.RED + "Loading player profile...");
        }
        Scheduler.runAsync(() -> {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(args[1]);
            if (offlinePlayer.hasPlayedBefore()) {
                sender.sendMessage(ChatColor.RED + "Resetting stats...");
                if (sender != Bukkit.getConsoleSender()) {
                    Bukkit.getLogger().info(ChatColor.RED + "Resetting stats...");
                }
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(offlinePlayer.getUniqueId(), true, false);
                for (Entry<String, Integer> entry : stats.getPlayerElos().entrySet()) {
                    if (scope.equalsIgnoreCase("any") || scope.equalsIgnoreCase("all")
                            || scope.equalsIgnoreCase("elo") || scope.equalsIgnoreCase(entry.getKey())) {
                        sender.sendMessage(ChatColor.RED + entry.getKey()
                                + "= old: " + entry.getValue() + ", new: " + DatabaseManager.startingElo);
                        if (sender != Bukkit.getConsoleSender()) {
                            Bukkit.getLogger().info(ChatColor.RED + entry.getKey()
                                    + "= old: " + entry.getValue() + ", new: " + DatabaseManager.startingElo);
                        }
                        stats.getPlayerElos().put(entry.getKey(), DatabaseManager.startingElo);
                    }
                }
                if (scope.equalsIgnoreCase("any") || scope.equalsIgnoreCase("all")
                        || scope.equalsIgnoreCase("kills")) {
                    sender.sendMessage(ChatColor.RED + "Kills= old: " + stats.getKills() + ", new: " + 0);
                    if (sender != Bukkit.getConsoleSender()) {
                        Bukkit.getLogger().info(ChatColor.RED + "Kills= old: " + stats.getKills() + ", new: " + 0);
                    }
                    stats.setKills(0);
                }
                if (scope.equalsIgnoreCase("any") || scope.equalsIgnoreCase("all")
                        || scope.equalsIgnoreCase("deaths")) {
                    sender.sendMessage(ChatColor.RED + "Deaths= old: " + stats.getDeaths() + ", new: " + 0);
                    if (sender != Bukkit.getConsoleSender()) {
                        Bukkit.getLogger().info(ChatColor.RED + "Deaths= old: " + stats.getDeaths()
                                + ", new: " + 0);
                    }
                    stats.setDeaths(0);
                }
                if (scope.equalsIgnoreCase("any") || scope.equalsIgnoreCase("all")
                        || scope.toLowerCase().contains("party")) {
                    sender.sendMessage(ChatColor.RED + "Party Wins= old: " + stats.getPartyVsPartyWins()
                            + ", new: " + 0);
                    if (sender != Bukkit.getConsoleSender()) {
                        Bukkit.getLogger().info(ChatColor.RED + "Party Wins= old: " + stats.getPartyVsPartyWins()
                                + ", new: " + 0);
                    }
                    stats.setPartyVsPartyWins(0);
                }
                if (scope.equalsIgnoreCase("any") || scope.equalsIgnoreCase("all")
                        || scope.equalsIgnoreCase("brackets")) {
                    sender.sendMessage(ChatColor.RED + "Brackets Wins= old: " + stats.getBracketsWins()
                            + ", new: " + 0);
                    if (sender != Bukkit.getConsoleSender()) {
                        Bukkit.getLogger().info(ChatColor.RED + "Brackets Wins= old: " + stats.getBracketsWins()
                                + ", new: " + 0);
                    }
                    stats.setBracketsWins(0);
                }
                if (scope.equalsIgnoreCase("any") || scope.equalsIgnoreCase("all")
                        || scope.equalsIgnoreCase("lms")) {
                    sender.sendMessage(ChatColor.RED + "LMS Wins= old: " + stats.getLMSWins() + ", new: " + 0);
                    if (sender != Bukkit.getConsoleSender()) {
                        Bukkit.getLogger().info(ChatColor.RED + "LMS Wins= old: " + stats.getLMSWins()
                                + ", new: " + 0);
                    }
                    stats.setLmsWins(0);
                }
                sender.sendMessage(ChatColor.RED + "Saving stats...");
                if (sender != Bukkit.getConsoleSender()) {
                    Bukkit.getLogger().info(ChatColor.RED + "Saving stats...");
                }
                stats.save();
                sender.sendMessage(ChatColor.RED + offlinePlayer.getName()
                        + "(UUID" + offlinePlayer.getUniqueId() + ") '" + scope + "' stats have been reset!");
                Bukkit.getLogger().info(sender.getName() + " has reset " + offlinePlayer.getName()
                        + "(UUID" + offlinePlayer.getUniqueId() + ")'s stats: " + scope);
            } else {
                sender.sendMessage(ChatColor.RED + "That player has not played on this server!");
            }
        });
        return true;
    }

    private boolean restoreElo(final CommandSender sender, String[] args) {
        Player player = Bukkit.getPlayer(args[1]);
        if (player == null) {
            Scheduler.runAsync(() -> {
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(args[1]);
                Scheduler.runSync(() -> {
                    if (sender != null) {
                        UUID playerId = null;
                        try {
                            playerId = UUID.fromString(args[1]);
                        } catch (IllegalArgumentException ignored) {
                        }
                        if (!offlinePlayer.hasPlayedBefore() && playerId == null) {
                            sender.sendMessage(ChatColor.RED + "That player has not played on this server!");
                        } else {
                            if (playerId == null) {
                                playerId = offlinePlayer.getUniqueId();
                            }
                            int fightCount = 0;
                            try {
                                fightCount = Integer.parseInt(args[2]);
                            } catch (IllegalArgumentException ignored) {
                                sender.sendMessage(ChatColor.RED
                                        + "/sprac rollbackelo <online player:uuid> <number of fights>");
                                return;
                            }
                            if (!Duel.eloFights.containsKey(playerId)) {
                                sender.sendMessage(ChatColor.RED + "No recent ranked matchs found!");
                                return;
                            }
                            List<EloChange> eloChanges = Duel.eloFights.get(playerId);
                            sender.sendMessage(ChatColor.RED + "Reviving "
                                    + playerId + "'s " + fightCount + " previous ranked fights...");
                            ListIterator<EloChange> changeIterator = eloChanges.listIterator(eloChanges.size());
                            DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId, true, false);
                            while (changeIterator.hasPrevious() && stats != null) {
                                fightCount--;
                                EloChange eloChange = changeIterator.previous();
                                int elo = stats.getElo(eloChange.getKit());
                                int restoredElo = elo - eloChange.getEloChange();
                                stats.getPlayerElos().put(Stats.eloColumn(eloChange.getKit()), restoredElo);
                                sender.sendMessage(ChatColor.GRAY + "Kit: " + eloChange.getKit().getName()
                                        + ", old elo: " + elo + ", new elo: "
                                        + restoredElo + ", change: " + eloChange.getEloChange());
                                if (fightCount == 0) {
                                    break;
                                }
                            }
                            sender.sendMessage(ChatColor.GREEN + "Done. Saving stats...");
                            stats.save(true);
                            sender.sendMessage(ChatColor.GREEN + "Completed!");
                        }
                    }
                });
            });
        } else {
            UUID playerId = player.getUniqueId();
            int amount;
            try {
                amount = Integer.parseInt(args[2]);
            } catch (IllegalArgumentException ignored) {
                sender.sendMessage(ChatColor.RED + "/sprac rollbackelo <online player:uuid> <number of fights>");
                return true;
            }
            if (!Duel.eloFights.containsKey(playerId)) {
                sender.sendMessage(ChatColor.RED + "No recent ranked matchs found!");
                return true;
            }
            List<EloChange> eloChanges = Duel.eloFights.get(playerId);
            sender.sendMessage(ChatColor.RED + "Reviving " + playerId + "'s "
                    + amount + " previous ranked fights...");
            ListIterator<EloChange> changeIterator = eloChanges.listIterator(eloChanges.size());
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId, true, false);
            while (changeIterator.hasPrevious() && stats != null) {
                amount--;
                EloChange eloChange = changeIterator.previous();
                int elo = stats.getElo(eloChange.getKit());
                int restoredElo = elo - eloChange.getEloChange();
                stats.getPlayerElos().put(Stats.eloColumn(eloChange.getKit()), restoredElo);
                sender.sendMessage(ChatColor.GRAY + "Kit: " + eloChange.getKit().getName() + ", old elo: "
                        + elo + ", new elo: " + restoredElo + ", change: " + eloChange.getEloChange());
                if (amount == 0) {
                    break;
                }
            }
            sender.sendMessage(ChatColor.GREEN + "Done, saving stats...");
            stats.save(true);
            sender.sendMessage(ChatColor.GREEN + "Saving completed!");
        }
        return true;
    }

    private boolean showHelp(final CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "StrikePractice - Toppe's PvP Practice Plugin. Version: "
                + this.plugin.getDescription().getVersion());
        sender.sendMessage(ChatColor.YELLOW + "/sprac setlobby");
        sender.sendMessage(ChatColor.YELLOW + "/sprac setediting");
        sender.sendMessage(ChatColor.YELLOW + "/sprac reload");
        sender.sendMessage(ChatColor.YELLOW + "/sprac reloadmessages");
        sender.sendMessage(ChatColor.YELLOW + "/sprac getconfig <path>");
        sender.sendMessage(ChatColor.YELLOW + "/sprac info <player>");
        sender.sendMessage(ChatColor.YELLOW + "/sprac arenasworld");
        sender.sendMessage(ChatColor.YELLOW + "/sprac renamehand <name>");
        sender.sendMessage(ChatColor.YELLOW
                + "/sprac savedata|savearenas|savekits|savelanguageitems|savespawnitems");
        sender.sendMessage(ChatColor.YELLOW + "/sprac position");
        sender.sendMessage(ChatColor.YELLOW + "/sprac totalfights");
        sender.sendMessage(ChatColor.YELLOW + "/sprac spawncorner1|spawncorner2");
        sender.sendMessage(ChatColor.YELLOW + "/sprac cancel <player>");
        sender.sendMessage(ChatColor.YELLOW + "/sprac resetelo <kit> (resets everyone's elo)");
        sender.sendMessage(ChatColor.YELLOW
                + "/sprac resetstats <player> [elo, kitName, deaths, kills, lms, brackets, partywins, all]");
        sender.sendMessage(ChatColor.YELLOW + "/sprac reviveelo <player:uuid> <number of fights>");
        sender.sendMessage(ChatColor.YELLOW + "/sprac goldenhead");
        sender.sendMessage(ChatColor.RED + "NEW: /sprac placeholders - browse placeholders");
        sender.sendMessage(ChatColor.YELLOW + "/sprac placeholder <text> - test a placeholder");
        if (this.plugin.getKnockbackManager() == null) {
            sender.sendMessage(ChatColor.GRAY + "(knockback disabled)");
        } else {
            sender.sendMessage(ChatColor.GOLD + "Knockback:");
            sender.sendMessage(ChatColor.YELLOW + "/sprac onlycombo - only combo mode ");
            sender.sendMessage(ChatColor.YELLOW + "/sprac horizontal/vertical <value>");
            sender.sendMessage(ChatColor.YELLOW + "/sprac airhorizontal/vertical <value>");
            sender.sendMessage(ChatColor.YELLOW + "/sprac combohorizontal/vertical <value>");
            sender.sendMessage(ChatColor.YELLOW + "/sprac comboairhorizontal/vertical <value>");
        }
        return true;
    }

    private void importPlayerFiles(CommandSender sender) {
        int count = 0;
        long now = System.currentTimeMillis();
        long currentTime = System.currentTimeMillis();
        File file = new File(this.plugin.getDataFolder(), "playerdata");
        file.mkdirs();
        List<String> statColumns = Stats.allStatsColumns();
        File[] files = file.listFiles();
        if (sender != null) {
            sender.sendMessage(this.plugin.getPrefix() + ChatColor.YELLOW + "Converting total of "
                    + ChatColor.GOLD + files.length + ChatColor.YELLOW + " files. This might take a while.");
        }
        FlatFileDatabaseQuerier flatFileDatabaseQuerier = new FlatFileDatabaseQuerier(this.plugin);
        flatFileDatabaseQuerier.initialize();
        for (File currentFile : files) {
            try {
                if (currentFile.getName().endsWith(".yml")) {
                    UUID playerId = UUID.fromString(currentFile.getName().replace(".yml", ""));
                    for (String statName : (Iterable<String>) (statColumns)) {
                        int stat = flatFileDatabaseQuerier.getStat(playerId, statName);
                        this.plugin.getDatabaseManager().saveStat(playerId, statName, stat);
                    }
                    if (++count % 10 == 0 && currentTime + 10000L < System.currentTimeMillis()) {
                        currentTime = System.currentTimeMillis();
                        if (sender != null) {
                            double percentage = count / files.length * 100;
                            long estimatedMillis = files.length / count * (System.currentTimeMillis() - now);
                            long seconds = estimatedMillis / 1000L % 60L;
                            long minutes = (estimatedMillis - seconds) / 1000L / 60L;
                            sender.sendMessage(this.plugin.getPrefix()
                                    + ChatColor.YELLOW + "Converting files " + ChatColor.GOLD + count + "/"
                                    + files.length + ChatColor.YELLOW + ". " + ChatColor.GOLD + percentage + "%"
                                    + ChatColor.YELLOW + "ready. Estimated time remaining: " + ChatColor.GOLD
                                    + minutes + " minutes and " + seconds + " seconds" + ChatColor.YELLOW + ".");
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        sender.sendMessage(this.plugin.getPrefix() + ChatColor.RED + "File convertion successfully finished!");
    }

    private void exportPlayerFiles(CommandSender sender) {
        int count = 0;
        long now = System.currentTimeMillis();
        long currentTime = System.currentTimeMillis();
        File file = new File(this.plugin.getDataFolder(), "playerdata");
        file.mkdirs();
        List<String> statColumns = Stats.allStatsColumns();
        File[] files = file.listFiles();
        if (sender != null) {
            sender.sendMessage(this.plugin.getPrefix() + ChatColor.YELLOW + "Converting total of "
                    + ChatColor.GOLD + files.length + ChatColor.YELLOW + " files. This might take a while.");
        }
        FlatFileDatabaseQuerier flatFileDatabaseQuerier = new FlatFileDatabaseQuerier(this.plugin);
        flatFileDatabaseQuerier.initialize();
        for (File currentFile : files) {
            try {
                if (currentFile.getName().endsWith(".yml")) {
                    UUID playerId = UUID.fromString(currentFile.getName().replace(".yml", ""));
                    for (String statName : (Iterable<String>) (statColumns)) {
                        int stat = this.plugin.getDatabaseManager().getStat(playerId, statName);
                        flatFileDatabaseQuerier.saveStat(playerId, statName, stat);
                    }
                    if (++count % 10 == 0 && currentTime + 10000L < System.currentTimeMillis()) {
                        currentTime = System.currentTimeMillis();
                        if (sender != null) {
                            double percentage = count / files.length * 100;
                            long estimatedMillis = files.length / count * (System.currentTimeMillis() - now);
                            long seconds = estimatedMillis / 1000L % 60L;
                            long minutes = (estimatedMillis - seconds) / 1000L / 60L;
                            sender.sendMessage(this.plugin.getPrefix()
                                    + ChatColor.YELLOW + "Converting files " + ChatColor.GOLD + count + "/"
                                    + files.length + ChatColor.YELLOW + ". " + ChatColor.GOLD + percentage + "%"
                                    + ChatColor.YELLOW + "ready. Estimated time remaining: " + ChatColor.GOLD
                                    + minutes + " minutes and " + seconds + " seconds" + ChatColor.YELLOW + ".");
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        sender.sendMessage(this.plugin.getPrefix() + ChatColor.RED + "File convertion successfully finished!");
        sender.sendMessage(ChatColor.RED + "Disabling MySQL now!");
        this.plugin.mySQL.close();
        this.plugin.mySQL = null;
        this.plugin.isMySQL = false;
        this.plugin.getConfiguration().set("database.mysql", false);
        this.plugin.saveConfig();
        sender.sendMessage(ChatColor.RED + "MySQL disabled!");
    }
}
