package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.ArenaCommand;
import ga.strikepractice.epearlcooldown.PearlManager;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.Explosion;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.StringUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class BattleKitCommand implements CommandExecutor, TabCompleter {
    private static final String KIT_TYPES_JOINED =
            Arrays.stream(BattleKitType.values()).map(Object::toString).collect(Collectors.joining("|"));

    private final StrikePractice plugin;

    public BattleKitCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 1 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("edit"))) {
            return giveOrEditKit(sender, args);
        }
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player) sender;
        if (args.length == 0) {
            sendKitHelp(player);
            return true;
        }
        if (args.length == 1) {
            if (args[0].equalsIgnoreCase("list")) {
                return listKits(sender, player);
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("redo")) {
            return redoKit(player, args);
        }
        if (args[0].equalsIgnoreCase("create")) {
            return createKit(player, args);
        }
        if (args[0].equalsIgnoreCase("mergeeditedkits")) {
            return mergeEditedKits(player, args);
        }
        if (args[0].equalsIgnoreCase("deleteeditedkits")) {
            return deleteEditedKits(player, args);
        }
        if (args[0].equalsIgnoreCase("extramaterial")) {
            return addExtraMaterial(player, args);
        }
        if (args[0].equalsIgnoreCase("removematerial")) {
            return removeExtraMaterial(player, args);
        }
        if (args[0].equalsIgnoreCase("moveup")) {
            return moveKitUp(player, args);
        }
        if (args[0].equalsIgnoreCase("movedown")) {
            return moveKitDown(player, args);
        }
        if (args[0].equalsIgnoreCase("seticon") || args[0].equalsIgnoreCase("icon")) {
            return setIcon(player, args);
        }
        if (args[0].equalsIgnoreCase("displayname")) {
            return setDisplayName(player, args);
        }
        if ((args[0].equalsIgnoreCase("rankedcopy") || args[0].equalsIgnoreCase("copy")) && args.length > 1) {
            return copyKit(player, args);
        }
        if (args[0].equalsIgnoreCase("preview")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            KitPreview.openPreview(player, kit, this.plugin);
            return true;
        }
        if (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("show")) {
            return showKitInfo(player, args);
        }
        if (args[0].equalsIgnoreCase("setinv")) {
            return setInventory(player, args);
        }
        if (args[0].equalsIgnoreCase("delete")) {
            return deleteKit(player, args);
        }
        if (args[0].equalsIgnoreCase("bestof")) {
            return setBestOf(player, args);
        }
        if (args[0].equalsIgnoreCase("blockdisappear")) {
            return setBlockDisappear(player, args);
        }
        if (args[0].equalsIgnoreCase("cooldown") || args[0].equalsIgnoreCase("pearlcooldown")) {
            return setCooldown(player, args);
        }
        if (args[0].equalsIgnoreCase("saturation")) {
            return setSaturation(player, args);
        }
        if (args[0].equalsIgnoreCase("rename")) {
            return renameKit(player, args);
        }
        if (args[0].equalsIgnoreCase("types")) {
            return setKitTypes(player, args);
        }
        return configureKitRules(player, args);
    }

    private void createAutoKit(Player player, String kitName, KitEngine kitEngine, BattleKit kit) {
        DefaultBattleKit defaultBattleKit = new DefaultBattleKit(kitName);
        defaultBattleKit.setHelmet(player.getInventory().getHelmet());
        defaultBattleKit.setChestplate(player.getInventory().getChestplate());
        defaultBattleKit.setLeggings(player.getInventory().getLeggings());
        defaultBattleKit.setBoots(player.getInventory().getBoots());
        defaultBattleKit.getInventory().clear();
        defaultBattleKit.setInventory(new ArrayList<>(Arrays.asList(ItemStackUtil.getContents(player))));
        defaultBattleKit.setPotions(player.getActivePotionEffects());
        BattleKit namedCopy = kitEngine.createNamedCopy(kitName, kit);
        namedCopy.giveKitStuff(player, namedCopy);
        namedCopy.saveForStrikePractice();
        player.updateInventory();
        player.sendMessage(ChatColor.YELLOW + "--------------------------------");
        player.sendMessage(ChatColor.GREEN
                + "Automatically created a kit based on its name. You can edit it with /Battlekit commands.");
        player.chat("/battlekit info " + kitName);
        ClickableMessage.sendMessage(player,
                ChatColor.RED + "" + ChatColor.BOLD + "Click here to get generate a new loadout",
                "/battlekit redo " + kitName);
        player.sendMessage("");
        ClickableMessage.sendMessage(player, ChatColor.GOLD + "Click here to save the loadout.",
                "/battlekit setinv " + kitName);
        player.sendMessage("");
        if (!namedCopy.isElo()) {
            ClickableMessage.sendMessage(player,
                    ChatColor.GOLD + "Or click here to create ranked version of the kit.",
                    "/battlekit rankedcopy " + kitName);
        }
        if (kitName.contains("build")) {
            namedCopy.setBuild(true);
            player.sendMessage(ChatColor.RED
                    + "Automatically set 'build: true' because the kit name contains 'build'.");
        }
        if (kitName.contains("bedwars")) {
            namedCopy.setBedwars(true);
            player.sendMessage(ChatColor.RED
                    + "Automatically set 'bedwars: true' because the kit name contains 'bedwars'.");
        }
        if (kitName.contains("parkour")) {
            namedCopy.setParkour(true);
            player.sendMessage(ChatColor.RED
                    + "Automatically set 'parkour: true' because the kit name contains 'parkour'.");
        }
        if (kitName.endsWith("bo3") || kitName.contains("bestof")) {
            namedCopy.setBestOf(3);
            player.sendMessage(ChatColor.RED + "Automatically set the kit to be best of 3 rounds.");
        }
        if (namedCopy.isElo() && this.plugin.isMySQL) {
            player.sendMessage(ChatColor.RED + "Restart the server to make sure SQL database works.");
            this.plugin.getDatabaseManager().warnRestartDatabase();
        }
        for (String command : ArenaCommand.SPECIAL_ARENA_KEYWORDS) {
            if (kitName.contains(command)) {
                player.sendMessage(ChatColor.GREEN
                        + "Seems like this kit will need its own arenas. Do not forget to set /arena kits. Otherwise this kit may use any arena.");
                return;
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 2) {
            return this.plugin.kits.stream().map(BattleKit::getName)
                    .filter(suggestion -> suggestion.toLowerCase().contains(args[1].toLowerCase()))
                    .sorted(new ContainsComparator(args[1])).collect(Collectors.toList());
        }
        return args.length == 1 ? Stream.of("create", "delete", "seticon",
                "displayname", "setinv", "bow", "elo", "horse", "combo", "nohunger", "editable",
                "types", "extramaterial", "info", "preview", "list", "give", "deleteeditedkits",
                "chestaccess", "copy", "moveup", "movedown", "stickspawn", "removematerial",
                "healthbar", "bridges", "bedwars", "mergeeditedkits", "deathcountdown", "bestofreset", "pearlcooldown",
                "nodamage", "nofalldamage", "shootfireballs", "fireballjumps", "tntjumps", "autotnt",
                "blockdisappear", "killregen", "crafting", "build", "parkour").filter(suggestion ->
                suggestion.toLowerCase().contains(args[0].toLowerCase()))
                .sorted(new ContainsComparator(args[0])).collect(Collectors.toList()) : null;
    }

    private boolean redoKit(final Player player, String[] args) {
        String lowerCase = args[1].toLowerCase();
        BattleKit kit = BattleKit.getKit(lowerCase);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        this.plugin.kits.remove(kit);
        if (BattleKit.getKit(lowerCase) != null) {
            player.sendMessage(ChatColor.RED + "That kit already exists.");
            return true;
        }
        if (!StringUtil.isAlphaNumeric(args[1])) {
            player.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
            return true;
        }
        player.sendMessage(ChatColor.BLUE + "Creating a new loadout: " + args[1]);
        KitEngine kitEngine = new KitEngine();
        kitEngine.loadDatabase(ignoredArgument -> {
            BattleKit selectedKit = kitEngine.findKit(lowerCase);
            if (selectedKit != null) {
                this.createAutoKit(player, lowerCase, kitEngine, selectedKit);
            }
        });
        return true;
    }

    private boolean createKit(final Player player, String[] args) {
        String lowerCase = args[1].toLowerCase();
        if (BattleKit.getKit(lowerCase) != null) {
            player.sendMessage(ChatColor.RED + "That kit already exists.");
            return true;
        }
        if (!StringUtil.isAlphaNumeric(args[1])) {
            player.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
            return true;
        }
        player.sendMessage(ChatColor.BLUE + "Creating a new kit: " + args[1]);
        KitEngine kitEngine = new KitEngine();
        kitEngine.loadDatabase(ignoredArgument -> {
            BattleKit kit = kitEngine.findKit(lowerCase);
            if (kit != null) {
                this.createAutoKit(player, lowerCase, kitEngine, kit);
            }
        });
        return true;
    }

    private boolean mergeEditedKits(final Player player, String[] args) {
        if (args.length > 2) {
            if (args[2].equalsIgnoreCase("clear")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setMergedEditor(null);
                player.sendMessage(ChatColor.BLUE + "Merged Kit editor cleared!");
                return true;
            }
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            BattleKit selectedKit = BattleKit.getKit(args[2]);
            if (selectedKit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setMergedEditor(selectedKit.getName());
            player.sendMessage(ChatColor.BLUE + "Edited versions of '" + selectedKit.getName()
                    + "' will load when giving '" + kit.getName() + "'.");
        } else {
            player.sendMessage(ChatColor.GOLD + "/Battlekit mergeeditedkits <kit name> <editable kit>");
        }
        return true;
    }

    private boolean deleteEditedKits(final Player player, String[] args) {
        final BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        player.sendMessage(ChatColor.GOLD + "Starting to delete edited kits...");
        Scheduler.runAsync(new Runnable() {
            int counter = 0;

            final List<String> failedDeletions = new ArrayList<>();

                    @Override
            public void run() {
                try {
                    for (OfflinePlayer offlinePlayer : Bukkit.getOfflinePlayers()) {
                        if (offlinePlayer == null) {
                            continue;
                        }
                        try {
                            PlayerKits playerKits = BattleKitCommand.this.plugin.getPlayerKitsHandler()
                                    .loadFromFile(offlinePlayer.getUniqueId());
                            if (playerKits != null && playerKits.removeEditedKits(kit.getName())) {
                                playerKits.savePlayerKitsToFile();
                                SPDebugger.debug("Deleted edited kit '" + kit.getName() + "' from "
                                        + offlinePlayer.getName() + "'s playerkits and saved it.");
                                UUID player = playerKits.getPlayer();
                                if (player != null) {
                                    refreshOnlineKit(player, playerKits);
                                }
                                this.counter++;
                            }
                        } catch (Exception failure) {
                            String name = offlinePlayer.getName();
                            this.failedDeletions.add(name + " (" + offlinePlayer.getUniqueId()
                                    + "): " + failure.getMessage());
                            BattleKitCommand.this.plugin.getLogger().log(Level.SEVERE,
                                    "Failed to delete edited kits for player '" + name + "' ("
                                    + offlinePlayer.getUniqueId() + ") in kit '" + kit.getName() + "'", failure);
                        }
                    }
                    Scheduler.runSync(() -> {
                        Bukkit.getLogger().info(ChatColor.GOLD + "Succesfully deleted "
                                + this.counter + " edited kits!");
                        player.sendMessage(ChatColor.GOLD + "Succesfully deleted "
                                + this.counter + " edited kits!");
                        if (!this.failedDeletions.isEmpty()) {
                            Bukkit.getLogger().warning("Failed to delete edited kits for "
                                    + this.failedDeletions.size() + " player(s): " + this.failedDeletions);
                            player.sendMessage(ChatColor.RED + "Failed to delete edited kits for "
                                    + this.failedDeletions.size() + " player(s). Check console for details.");
                        }
                    });
                } catch (Exception failure) {
                    BattleKitCommand.this.plugin.getLogger().log(Level.SEVERE, "Failed to delete edited kits for '"
                            + kit.getName() + "': " + failure.getMessage(), failure);
                    Scheduler.runSync(() -> player.sendMessage(ChatColor.RED + "Failed to delete edited kits for '"
                            + kit.getName() + "'. Check console for details."));
                }
            }
        });
        return true;
    }

    private boolean addExtraMaterial(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (args.length >= 3 && args[2].equalsIgnoreCase("clear")) {
            kit.setRollbackExtraMaterials(new HashSet<>());
            player.sendMessage(ChatColor.RED + "Extra materials cleared!");
        } else if (args.length >= 3 && args[2].equalsIgnoreCase("all")) {
            kit.getExtraMaterialNames().clear();
            kit.addExtraRollbackMaterial("ALL_MATERIALS");
            player.sendMessage(ChatColor.BLUE + "All current extra rollback materials of the kit: "
                    + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
            player.sendMessage(ChatColor.RED + "All blocks added!");
            player.sendMessage(ChatColor.RED + "Note this only added 1.8.8 items. Add newer ones manually!");
        } else if (args.length >= 3) {
            Material material = Material.matchMaterial(args[2].toUpperCase());
            kit.addExtraRollbackMaterial(args[2].toUpperCase());
            player.sendMessage(ChatColor.BLUE + "The extra material '" + args[2].toUpperCase()
                    + "' has been added! Player's can now break this block and it will rollback.");
            player.sendMessage(ChatColor.BLUE + "All current extra rollback materials of the kit: "
                    + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
            if (material == null) {
                player.sendMessage(ChatColor.RED
                        + "Note: the item was unknown for 1.8 materials! This may be expected if you added a newer item. Otherwise, use correct names.");
            }
        } else {
            String itemType = ItemStackUtil.getItemTypeName(player.getItemInHand());
            SPDebugger.debug("Material in hand (raw): " + itemType);
            if (!itemType.equals("AIR") && !itemType.equals("LEGACY_AIR")) {
                kit.addExtraRollbackMaterial(itemType);
                player.sendMessage(ChatColor.BLUE + "The extra material '" + itemType
                        + "' has been added! Player's can now break this block and it will rollback.");
                player.sendMessage(ChatColor.BLUE + "All current extra rollback materials of the kit: "
                        + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
            } else {
                player.sendMessage(ChatColor.RED + "Hold something in your hand");
                player.sendMessage(ChatColor.BLUE + "All current extra rollback materials of the kit: "
                        + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
            }
        }
        return true;
    }

    private boolean removeExtraMaterial(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (args.length >= 3 && args[2].equalsIgnoreCase("all")) {
            kit.getExtraMaterialNames().clear();
            player.sendMessage(ChatColor.BLUE + "Removed all materials from extra breakable materials.");
            player.sendMessage(ChatColor.BLUE + "Remaining extra rollback materials: "
                    + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
        } else if (args.length >= 3) {
            String upperCase = args[2].toUpperCase();
            if (kit.getExtraMaterialNames().remove(upperCase)) {
                player.sendMessage(ChatColor.BLUE + "The extra material '" + upperCase + "' has been removed.");
            } else {
                player.sendMessage(ChatColor.RED + "The material '" + upperCase
                        + "' was not in the extra materials list.");
            }
            player.sendMessage(ChatColor.BLUE + "All current extra rollback materials of the kit: "
                    + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
        } else {
            String materialName = ItemStackUtil.getItemTypeName(player.getItemInHand());
            SPDebugger.debug("Material in hand (raw): " + materialName);
            if (!materialName.equals("AIR") && !materialName.equals("LEGACY_AIR")) {
                if (kit.getExtraMaterialNames().remove(materialName)) {
                    player.sendMessage(ChatColor.BLUE + "The extra material '"
                            + materialName + "' has been removed.");
                } else {
                    player.sendMessage(ChatColor.RED + "The material '" + materialName
                            + "' was not in the extra materials list.");
                }
                player.sendMessage(ChatColor.BLUE + "All current extra rollback materials of the kit: "
                        + kit.getExtraMaterialNames().toString().replace("[", "").replace("]", ""));
            } else {
                player.sendMessage(ChatColor.RED + "Hold something in your hand");
            }
        }
        return true;
    }

    private boolean moveKitUp(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        int currentIndex = this.plugin.kits.indexOf(kit);
        int previousIndex = currentIndex - 1;
        if (currentIndex >= 0 && currentIndex < this.plugin.kits.size() && previousIndex >= 0
                && previousIndex < this.plugin.kits.size()) {
            Collections.swap(this.plugin.kits, currentIndex, previousIndex);
            player.sendMessage(ChatColor.GOLD + "Moved the kit from " + currentIndex
                    + " to " + previousIndex + "!");
        } else {
            player.sendMessage(ChatColor.RED + "Can not move the kit anymore, it already has the first position!");
        }
        return true;
    }

    private boolean moveKitDown(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        int currentIndex = this.plugin.kits.indexOf(kit);
        int nextIndex = currentIndex + 1;
        if (currentIndex >= 0 && currentIndex < this.plugin.kits.size() && nextIndex >= 0
                && nextIndex < this.plugin.kits.size()) {
            Collections.swap(this.plugin.kits, currentIndex, nextIndex);
            player.sendMessage(ChatColor.GOLD + "Moved the kit from " + currentIndex + " to " + nextIndex + "!");
        } else {
            player.sendMessage(ChatColor.RED + "Can not move the kit anymore, it already has the last position!");
        }
        return true;
    }

    private boolean setIcon(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (!ItemStackUtil.isValid(player.getItemInHand())) {
            player.sendMessage(ChatColor.RED + "Hold something in your hand.");
            return true;
        }
        ItemStack heldItem = player.getItemInHand().clone();
        ItemMeta meta = heldItem.getItemMeta();
        if (!meta.hasDisplayName()) {
            player.sendMessage(ChatColor.RED + "The item does not have a name. Using "
                    + kit.getFancyName() + ChatColor.RESET + ChatColor.GRAY
                    + ". You can rename the icon with /sprac rename &6example_name");
        }
        if (!meta.hasDisplayName()) {
            String name = kit.getName();
            if (name.length() > 1) {
                name = name.substring(0, 1).toUpperCase() + name.substring(1);
            }
            name = name.replace("uhc", "UHC").replace("_", " ").replace("ranked", "Ranked");
            meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + name);
            player.sendMessage(ChatColor.RED + "The item doesn't have a displayname. Creating default: "
                    + meta.getDisplayName());
        }
        heldItem.setItemMeta(meta);
        kit.setIcon(heldItem);
        player.sendMessage(ChatColor.BLUE + "Icon set.");
        return true;
    }

    private boolean setDisplayName(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (kit.getIcon() == null) {
            player.sendMessage(ChatColor.RED
                    + "The kit doesn't have an icon. Set one first with /battlekit seticon " + kit.getName());
            return true;
        }
        if (args.length < 3) {
            player.sendMessage(ChatColor.GOLD + "/Battlekit displayname <kit name> <new display name>");
            return true;
        }
        StringBuilder builder = new StringBuilder();
        for (int index = 2; index < args.length; index++) {
            if (index > 2) {
                builder.append(" ");
            }
            builder.append(args[index]);
        }
        String displayName = builder.toString().replace("_", " ");
        displayName = CommonUtil.translateColors(displayName);
        ItemStack icon = kit.getIcon();
        ItemMeta meta = icon.getItemMeta();
        meta.setDisplayName(displayName);
        icon.setItemMeta(meta);
        kit.setIcon(icon);
        player.sendMessage(ChatColor.BLUE + "Kit icon display name set to: " + displayName);
        return true;
    }

    private boolean copyKit(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (kit.getIcon() == null) {
            player.sendMessage(ChatColor.RED + "The kit doesn't have an icon.");
            return true;
        }
        String copyKit = args[0].equalsIgnoreCase("copy") ? "copy" : "elo";
        if (args.length > 2) {
            copyKit = copyKit + args[2];
        }
        String kitName = kit.getName() + copyKit;
        if (BattleKit.getKit(kitName) != null) {
            player.sendMessage(ChatColor.RED + "That kit already exists!");
            return true;
        }
        DefaultBattleKit defaultBattleKit = new DefaultBattleKit(kitName);
        defaultBattleKit.setInventory(new ArrayList<>(kit.getInventory()));
        defaultBattleKit.setHelmet(kit.getHelmet() == null ? null : kit.getHelmet().clone());
        defaultBattleKit.setChestplate(kit.getChestplate() == null ? null : kit.getChestplate().clone());
        defaultBattleKit.setLeggings(kit.getLeggings() == null ? null : kit.getLeggings().clone());
        defaultBattleKit.setBoots(kit.getBoots() == null ? null : kit.getBoots().clone());
        defaultBattleKit.setTypes(kit.getKitTypes());
        defaultBattleKit.setBuild(kit.isBuild());
        defaultBattleKit.setChestAccess(kit.isChestAccess());
        defaultBattleKit.setCombo(kit.isCombo());
        defaultBattleKit.setBedwars(kit.isBedwars());
        defaultBattleKit.setBridges(kit.isBridges());
        defaultBattleKit.setHorse(kit.isHorse());
        defaultBattleKit.setOnlyBow(kit.isOnlyBow());
        defaultBattleKit.setNoHunger(kit.isNoHunger());
        defaultBattleKit.setElo(args[0].toLowerCase().contains("ranked"));
        defaultBattleKit.setBestOf(kit.getBestOf());
        defaultBattleKit.setNoDamage(kit.isNoDamage());
        defaultBattleKit.setShootFireballs(kit.isShootFireballs());
        defaultBattleKit.setTNTJumps(kit.isTNTJumps());
        defaultBattleKit.setFireballJumps(kit.isFireballJumps());
        defaultBattleKit.setAutoTNT(kit.isAutoTNT());
        defaultBattleKit.setNoFallDamage(kit.isNoFallDamage());
        defaultBattleKit.setKillRegen(kit.isKillRegen());
        defaultBattleKit.setPearlCooldown(kit.getPearlCooldown());
        if (kit.isEditable()) {
            defaultBattleKit.setMergedEditor(kit.getName());
            player.sendMessage(ChatColor.BLUE + "Edited kits have been merged. Only " + kit.getName()
                    + " is editable and the edited version will be given when giving "
                    + defaultBattleKit.getName() + " (new copy).");
        }
        ItemStack icon = kit.getIcon().clone();
        ItemMeta meta = icon.getItemMeta();
        if (meta.hasDisplayName()) {
            meta.setDisplayName(kit.getIcon().getItemMeta().getDisplayName());
        } else {
            meta.setDisplayName(defaultBattleKit.getFancyName());
        }
        icon.setItemMeta(meta);
        defaultBattleKit.setIcon(icon);
        defaultBattleKit.saveForStrikePractice();
        boolean foundKit = false;
        for (Arena arena : this.plugin.getArenasManager().getArenas()) {
            if (arena.getKits().contains(kit.getName())) {
                arena.getKits().add(kitName);
                arena.setKits(new ArrayList<>(new HashSet<>(arena.getKits())));
                foundKit = true;
            }
        }
        if (foundKit) {
            player.sendMessage(ChatColor.GREEN + "Arena kits have been updated automatically!");
        }
        player.sendMessage(ChatColor.GREEN + "Successfully created a ranked copy of " + kit.getFancyName()
                + ChatColor.RESET + ChatColor.GREEN + "(" + kit.getName() + ")");
        if (kitName.contains("premium")) {
            defaultBattleKit.getKitTypes().add(BattleKitType.PREMIUM_QUEUE);
            player.sendMessage(ChatColor.RED + "Automatically made the kit premium kit");
        }
        return true;
    }

    private boolean showKitInfo(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        player.sendMessage(ChatColor.GOLD + "BattleKit Info: " + kit.getName());
        player.sendMessage(ChatColor.YELLOW + "Types: "
                + kit.getKitTypes().toString().replace("[", "").replace("]", ""));
        player.sendMessage(ChatColor.YELLOW + "Merged Editor: " + kit.getMergedEditor());
        player.sendMessage(ChatColor.YELLOW + "Build: " + kit.isBuild());
        player.sendMessage(ChatColor.YELLOW + "Combo: " + kit.isCombo());
        player.sendMessage(ChatColor.YELLOW + "Horse: " + kit.isHorse());
        player.sendMessage(ChatColor.YELLOW + "Bow Only: " + kit.isOnlyBow());
        player.sendMessage(ChatColor.YELLOW + "Elo: " + kit.isElo());
        player.sendMessage(ChatColor.YELLOW + "Players can edit: " + kit.isEditable());
        player.sendMessage(ChatColor.YELLOW + "Chest access: " + kit.isChestAccess());
        player.sendMessage(ChatColor.YELLOW + "No hunger: " + kit.isNoHunger());
        player.sendMessage(ChatColor.YELLOW + "Best of: " + kit.getBestOf());
        player.sendMessage(ChatColor.YELLOW + "Stick spawn: " + kit.isStickSpawn());
        player.sendMessage(ChatColor.YELLOW + "Health bar: " + kit.isHealthbar());
        player.sendMessage(ChatColor.YELLOW + "Parkour: " + kit.isParkour());
        player.sendMessage(ChatColor.YELLOW + "Bedwars: " + kit.isBedwars());
        player.sendMessage(ChatColor.YELLOW + "Respawn countdown: " + !kit.isNoDeathCountdown());
        player.sendMessage(ChatColor.YELLOW + "Bridges: " + kit.isBridges());
        player.sendMessage(ChatColor.YELLOW + "No damage (e.g sumo): " + kit.isNoDamage());
        player.sendMessage(ChatColor.YELLOW + "No fall damage: " + kit.isNoFallDamage());
        player.sendMessage(ChatColor.YELLOW + "Auto Ignite TNT: " + kit.isAutoTNT());
        player.sendMessage(ChatColor.YELLOW + "Shoot Fireballs: " + kit.isShootFireballs());
        player.sendMessage(ChatColor.YELLOW + "Reset inventory and heal on kill: " + kit.isKillRegen());
        player.sendMessage(ChatColor.YELLOW + "Pearl Cooldown: " + kit.getPearlCooldown()
                + "s " + ChatColor.GRAY + (kit.getPearlCooldown() == 0
                ? "(default " + PearlManager.getCooldown() + "s, -1 to disable)" : "(-1 to disable)"));
        if (ItemStackUtil.getAllowBedExplosion()) {
            boolean hasBedExplosion = kit.getBedExplosion() != null;
            player.sendMessage(ChatColor.YELLOW + "Explosive Beds: " + hasBedExplosion
                    + (hasBedExplosion ? " (" + kit.getBedExplosion() + ")" : ""));
        }
        String disappearTime = kit.getBlockDisappear() == 0 ? "(disabled)" : "";
        player.sendMessage(ChatColor.YELLOW + "Blocks disappear: " + kit.getBlockDisappear() / 20
                + "s " + disappearTime);
        return true;
    }

    private boolean setInventory(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        player.updateInventory();
        boolean hasItems = kit.getInventory().stream().anyMatch(ItemStackUtil::isValid);
        kit.setHelmet(player.getInventory().getHelmet());
        kit.setChestplate(player.getInventory().getChestplate());
        kit.setLeggings(player.getInventory().getLeggings());
        kit.setBoots(player.getInventory().getBoots());
        kit.getInventory().clear();
        kit.setInventory(new ArrayList<>(Arrays.asList(ItemStackUtil.getContents(player))));
        kit.setPotions(player.getActivePotionEffects());
        player.sendMessage(ChatColor.BLUE
                + "You have updated potion effects, armor and inventory contents of the kit.");
        if (hasItems) {
            player.sendMessage(ChatColor.RED
                    + "The kit was edited but player kits (kit editor kits) weren't affected. Use \"/battlekit deleteeditedkits "
                    + kit.getName() + "\" to delete all player kits.");
        }
        return true;
    }

    private boolean deleteKit(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        this.plugin.kits.remove(kit);
        player.sendMessage(ChatColor.BLUE + "Deleted a BattleKit.");
        return true;
    }

    private boolean setBestOf(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (args.length > 2) {
            try {
                int duration = Integer.parseInt(args[2]);
                if (duration < 1) {
                    player.sendMessage(ChatColor.RED + "The number should be greater than 0");
                } else {
                    kit.setBestOf(duration);
                    player.sendMessage(ChatColor.BLUE + "The kit is now best of "
                            + duration + " (best of only works in duels)");
                }
            } catch (Exception ignored) {
                player.sendMessage(ChatColor.GRAY + "/battlekit bestof <kit name> <number>");
            }
        } else {
            player.sendMessage(ChatColor.GRAY + "/battlekit bestof <kit name> <number>");
        }
        return true;
    }

    private boolean setBlockDisappear(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (args.length > 2) {
            try {
                int amount = Integer.parseInt(args[2]);
                kit.setBlockDisappear(amount * 20);
                if (amount > 0) {
                    player.sendMessage(ChatColor.BLUE + "The blocks in the kit will disappear in "
                            + amount + " seconds");
                    if (!kit.isBuild()) {
                        player.sendMessage(ChatColor.RED
                                + "Note: use /battlekit build <kit> to enable build. Otherwise players won't be able to build with this kit.");
                    }
                } else {
                    player.sendMessage(ChatColor.BLUE + "The blocks will no longer disappear.");
                }
            } catch (Exception ignored) {
                player.sendMessage(ChatColor.GRAY + "/battlekit blockdisappear <kit name> <seconds | 0>");
            }
        } else {
            player.sendMessage(ChatColor.GRAY + "/battlekit blockdisappear <kit name> <seconds | 0>");
        }
        return true;
    }

    private boolean setCooldown(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (args.length > 2) {
            try {
                int limit = Integer.parseInt(args[2]);
                player.sendMessage(ChatColor.GRAY + "-1 to disable pearl cooldown for this kit");
                player.sendMessage(ChatColor.GRAY + "0 to use the default cooldown");
                if (limit < -1) {
                    player.sendMessage(ChatColor.RED + "Invalid option: " + limit + " (must be -1 or greater)");
                } else {
                    kit.setPearlCooldown(limit);
                    player.sendMessage(ChatColor.BLUE + "Kit pearl cooldown set to " + limit);
                }
            } catch (Exception ignored) {
                player.sendMessage(ChatColor.GRAY + "/battlekit pearlcooldown <kit name> <number>");
            }
        } else {
            player.sendMessage(ChatColor.GRAY + "/battlekit pearlcooldown <kit name> <number>");
        }
        return true;
    }

    private boolean setSaturation(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        if (args.length > 2) {
            try {
                float multiplier = Float.parseFloat(args[2]);
                if (multiplier < 0.0F) {
                    player.sendMessage(ChatColor.RED + "Invalid option: " + multiplier + " (must be 0 or greater)");
                } else {
                    kit.setSaturation(multiplier);
                    player.sendMessage(ChatColor.BLUE + "Kit saturation set to " + multiplier);
                }
            } catch (Exception ignored) {
                player.sendMessage(ChatColor.GRAY + "/battlekit saturation <kit name> <level>");
            }
        } else {
            player.sendMessage(ChatColor.GRAY + "/battlekit saturation <kit name> <level>");
        }
        return true;
    }

    private boolean renameKit(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        String name = kit.getName();
        kit.setName(args[2].toLowerCase());
        player.sendMessage(ChatColor.RED + "Kit " + name + " was renamed: " + kit.getName());
        int count = 0;
        for (Arena arena : this.plugin.getArenasManager().getArenas()) {
            if (arena.getKits().remove(name)) {
                arena.getKits().add(kit.getName());
                count++;
            }
        }
        this.plugin.getArenasManager().saveArenas();
        if (count > 0) {
            player.sendMessage(ChatColor.GREEN + "Renamed the kit in " + count + " arena(s)!");
        }
        player.sendMessage(ChatColor.GRAY
                + "This may cause issues with player kits (if editable), merged kits (e.g ranked and unranked kits) and other configurations. (Anyway, restarting is recommended)");
        return true;
    }

    private boolean setKitTypes(final Player player, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        Object rawBattleKitType = null;
        String kitOption = null;
        if (args.length <= 2) {
            player.sendMessage(ChatColor.GRAY + "/battlekit types <kit name> <" + KIT_TYPES_JOINED + ">");
            player.sendMessage(ChatColor.GRAY + "/battlekit types <kit name> clear");
            return true;
        }
        kitOption = args[2].toLowerCase();
        if (kitOption.contains("clear")) {
            kit.getKitTypes().clear();
            player.sendMessage(ChatColor.RED + "Kit types cleared!");
            return true;
        }
        rawBattleKitType = BattleKitType.byName(kitOption.replace("!", ""));
        if (rawBattleKitType == null) {
            player.sendMessage(ChatColor.RED + "Invalid type!");
            player.sendMessage(ChatColor.GRAY + "/battlekit types <kit name> <" + KIT_TYPES_JOINED + ">");
            player.sendMessage(ChatColor.GRAY + "/battlekit types <kit name> clear");
        } else {
            kit.getKitTypes().remove(BattleKitType.ANY);
            if (!kitOption.startsWith("!")) {
                kit.getKitTypes().add((BattleKitType) rawBattleKitType);
                player.sendMessage(ChatColor.BLUE + "Kit type added! All types: "
                        + kit.getKitTypes().toString().replace("[", "").replace("]", ""));
            } else {
                for (BattleKitType battleKitType : BattleKitType.values()) {
                    if (!battleKitType.equals(rawBattleKitType) && !battleKitType.equals(BattleKitType.ANY)
                            && !battleKitType.equals(BattleKitType.PREMIUM_QUEUE)
                            && !battleKitType.equals(BattleKitType.NONE)) {
                        kit.getKitTypes().add(battleKitType);
                    }
                }
                player.sendMessage(ChatColor.BLUE + "Kit types added! All types: "
                        + kit.getKitTypes().toString().replace("[", "").replace("]", ""));
            }
            if (rawBattleKitType == BattleKitType.PREMIUM_QUEUE && !kit.isElo()) {
                kit.setElo(true);
                player.sendMessage(ChatColor.RED + "The kit is now an elo kit. Premium matches are always ranked!");
            }
        }
        return true;
    }

    private boolean configureKitRules(final Player player, String[] args) {
        if (args[0].equalsIgnoreCase("toggleeditable") || args[0].equalsIgnoreCase("editable")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setEditable(!kit.isEditable());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is editable: " + kit.isEditable());
        } else if (args[0].equalsIgnoreCase("nodamage") || args[0].equalsIgnoreCase("damage")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setNoDamage(!kit.isNoDamage());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                    + " no damage (but allow hits): " + kit.isNoDamage());
        } else if (args[0].equalsIgnoreCase("nofalldamage") || args[0].equalsIgnoreCase("falldamage")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setNoFallDamage(!kit.isNoFallDamage());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                    + " no fall damage: " + kit.isNoFallDamage());
        } else if (args[0].equalsIgnoreCase("killregen")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setKillRegen(!kit.isKillRegen());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                    + " reset inventory and heal on kill: " + kit.isKillRegen());
        } else if (args[0].equalsIgnoreCase("autotnt")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setAutoTNT(!kit.isAutoTNT());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " auto-TNT: " + kit.isAutoTNT());
        } else if (args[0].equalsIgnoreCase("tntjumps")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setTNTJumps(!kit.isTNTJumps());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " TNT Jumps: " + kit.isTNTJumps());
        } else if (args[0].equalsIgnoreCase("shootfireballs")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setShootFireballs(!kit.isShootFireballs());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                    + " shoots fireballs: " + kit.isShootFireballs());
        } else if (args[0].equalsIgnoreCase("fireballjumps")) {
            BattleKit kit = BattleKit.getKit(args[1]);
            if (kit == null) {
                player.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            kit.setFireballJumps(!kit.isFireballJumps());
            player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                    + " fireball jumps: " + kit.isFireballJumps());
        } else {
            if (ItemStackUtil.getAllowBedExplosion() && args[0].equalsIgnoreCase("explosivebeds")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                if (args.length <= 3) {
                    Explosion explosion = kit.getBedExplosion();
                    if (explosion == null) {
                        player.sendMessage(ChatColor.RED
                                + "Usage: /Battlekit explosivebeds <kit name> <radius> <allow-fire>");
                        player.sendMessage(ChatColor.GRAY + "Example: /Battlekit explosivebeds " + kit.getName()
                                + " 5.5 true");
                        player.sendMessage(ChatColor.GRAY
                                + "To disable (It already is): /Battlekit explosivebeds " + kit.getName());
                    } else {
                        kit.setBedExplosion(null);
                        player.sendMessage(ChatColor.RED + "Disabled explosive-beds for kit " + kit.getName()
                                + " (" + explosion + ")");
                    }
                    return true;
                }
                try {
                    float speed = Float.parseFloat(args[2]);
                    boolean enabled = Boolean.parseBoolean(args[3]);
                    Explosion explosion = new Explosion(speed, enabled);
                    kit.setBedExplosion(explosion);
                    player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                            + " explosive-beds info: " + explosion);
                } catch (Throwable ignored) {
                    player.sendMessage(ChatColor.RED + "Invalid command values");
                    player.sendMessage(ChatColor.RED
                            + "Usage: /Battlekit explosivebeds <kit name> <radius> <allow-fire>");
                    player.sendMessage(ChatColor.GRAY + "Example: /Battlekit explosivebeds " + kit.getName()
                            + " 5.5 true");
                    player.sendMessage(ChatColor.GRAY + "To disable: /Battlekit explosivebeds " + kit.getName());
                }
                return true;
            }
            if (args[0].toLowerCase().contains("anticheat") || args[0].toLowerCase().contains("cheatbreaker")
                    || args[0].toLowerCase().contains("strikecheat")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setAnticheatProtected(!kit.isAnticheatProtected());
                player.sendMessage(ChatColor.BLUE + "(removed feature) Kit " + kit.getName()
                        + " is StrikeCheat protected: " + kit.isAnticheatProtected());
            } else if (args[0].equalsIgnoreCase("stickspawn") || args[0].toLowerCase().contains("freeze")
                    || args[0].equalsIgnoreCase("stickyspawn")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setStickSpawn(!kit.isStickSpawn());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                        + " is sticky spawn: " + kit.isStickSpawn());
            } else if (args[0].equalsIgnoreCase("deathcountdown") || args[0].equalsIgnoreCase("respawncountdown")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setNoDeathCountdown(!kit.isNoDeathCountdown());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                        + " is death countdown: " + !kit.isNoDeathCountdown());
            } else if (args[0].equalsIgnoreCase("bestofreset")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setNoBestOfRollback(!kit.isNoBestOfRollback());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                        + " is reset between rounds: " + !kit.isNoBestOfRollback());
            } else if (args[0].equalsIgnoreCase("bridge") || args[0].equalsIgnoreCase("bridges")
                    || args[0].equalsIgnoreCase("mlgrush")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setBridges(!kit.isBridges());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is bridges: " + kit.isBridges());
                player.sendMessage(ChatColor.YELLOW + "Place portals near both spawn locations.");
                player.sendMessage(ChatColor.GRAY
                        + "TIP: You can use /battlekit bestofreset <kit> to disable rollback between rounds.");
            } else if (args[0].equalsIgnoreCase("bedwars")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setBedwars(!kit.isBedwars());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is bedwars: " + kit.isBedwars());
                player.sendMessage(ChatColor.YELLOW + "Place beds (or portals) near both spawn locations.");
                ClickableMessage.sendMessage(player,
                        ChatColor.GRAY + "Click here to toggle whether there's countdown when you die",
                        "/battlekit deathcountdown " + kit.getName());
            } else if (args[0].equalsIgnoreCase("parkour")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setParkour(!kit.isParkour());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is parkour: " + kit.isParkour());
                player.sendMessage(ChatColor.YELLOW + "Place pressure plates in the finish line.");
            } else if (args[0].equalsIgnoreCase("boxing")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setBoxing(!kit.isBoxing());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is boxing: " + kit.isBoxing());
                player.sendMessage(ChatColor.YELLOW + "If you hit someone 100 times they will die.");
            } else if (args[0].equalsIgnoreCase("healthbar")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                } else {
                    kit.setHealthbar(!kit.isHealthbar());
                    player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                            + " has health bar activated: " + kit.isHealthbar());
                }
            } else if (args[0].equalsIgnoreCase("togglebow") || args[0].equalsIgnoreCase("bow")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setOnlyBow(!kit.isOnlyBow());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is only bow: " + kit.isOnlyBow());
            } else if (args[0].equalsIgnoreCase("hunger") || args[0].equalsIgnoreCase("nohunger")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setNoHunger(!kit.isNoHunger());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is no-hunger: " + kit.isNoHunger());
            } else if (args[0].equalsIgnoreCase("chestaccess") || args[0].equalsIgnoreCase("chest")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setChestAccess(!kit.isChestAccess());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                        + " has chest access: " + kit.isChestAccess());
            } else if (args[0].equalsIgnoreCase("toggleelo") || args[0].equalsIgnoreCase("elo")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setElo(!kit.isElo());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is elo: " + kit.isElo());
                if (kit.isElo() && this.plugin.isMySQL) {
                    this.plugin.mySQL.addKitColumn(kit);
                    player.sendMessage(ChatColor.RED + "Restart the server to make sure SQL database works.");
                    this.plugin.getDatabaseManager().warnRestartDatabase();
                }
            } else if (args[0].equalsIgnoreCase("togglehorse") || args[0].equalsIgnoreCase("horse")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setHorse(!kit.isHorse());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is horse: " + kit.isHorse());
            } else if (args[0].equalsIgnoreCase("togglecombo") || args[0].equalsIgnoreCase("combo")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setCombo(!kit.isCombo());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is combo: " + kit.isCombo());
            } else if (args[0].equalsIgnoreCase("togglebuild") || args[0].equalsIgnoreCase("build")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setBuild(!kit.isBuild());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName() + " is build: " + kit.isBuild());
            } else if (args[0].equalsIgnoreCase("togglecrafting") || args[0].equalsIgnoreCase("crafting")) {
                BattleKit kit = BattleKit.getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Kit not found.");
                    return true;
                }
                kit.setCraftingEnabled(!kit.isCraftingEnabled());
                player.sendMessage(ChatColor.BLUE + "Kit " + kit.getName()
                        + " is crafting: " + kit.isCraftingEnabled());
            }
        }
        return true;
    }

    private boolean giveOrEditKit(CommandSender sender, String[] args) {
        BattleKit kit = BattleKit.getKit(args[1]);
        if (kit == null) {
            sender.sendMessage(ChatColor.RED + "Kit not found.");
            return true;
        }
        Player player = sender instanceof Player ? (Player) sender : null;
        if (args.length > 2) {
            player = Bukkit.getPlayer(args[2]);
        }
        if (player == null) {
            sender.sendMessage(ChatColor.RED + "That player is not online");
            return true;
        }
        sender.sendMessage(ChatColor.RED + "Giving the kit to " + player.getName() + ".");
        kit.giveKitStuff(player, kit);
        if (args[0].equalsIgnoreCase("edit")) {
            sender.sendMessage(ChatColor.GREEN + "Use /battlekit setinv " + kit.getName()
                    + " to save the kit edits.");
        }
        return true;
    }

    private void sendKitHelp(final Player player) {
        player.sendMessage(ChatColor.GRAY
                + "Remember to reload the plugin or restart the server to to take effect with queue system.");
        player.sendMessage(ChatColor.GOLD + "/Battlekit create <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit delete <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit setIcon <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit displayname <kit name> <new display name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit setinv <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit bow <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit elo <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit horse <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit combo <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit nohunger <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit editable <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit types <kit name> <" + KIT_TYPES_JOINED + ">");
        player.sendMessage(ChatColor.GOLD + "/Battlekit types <kit name> clear");
        player.sendMessage(ChatColor.GOLD
                + "/Battlekit extramaterial <kit name> [material or \"all\"] - Add extra material players can break (hold in hand or type in the command)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit extramaterial <kit name> clear");
        player.sendMessage(ChatColor.GOLD
                + "/Battlekit removematerial <kit name> [material or \"all\"] - Remove extra material (hold in hand or type in the command)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit info <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit preview <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit list");
        player.sendMessage(ChatColor.GOLD + "/Battlekit give <kit name> player");
        player.sendMessage(ChatColor.GOLD + "/Battlekit deleteeditedkits <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit mergeeditedkits <kit name> <editable kit>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit mergeeditedkits <kit name> clear");
        player.sendMessage(ChatColor.GOLD + "/Battlekit chestaccess <kit name> (access chests in kit editor)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit copy <kit name> [1v1|premium|identifier]");
        player.sendMessage(ChatColor.GOLD + "/Battlekit moveup <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit movedown <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit stickspawn <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit healthbar <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit bridges <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit bedwars <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit parkour <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit bestof <kit name> <best of x rounds>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit deathcountdown <kit name> - (countdown when respawning)");
        player.sendMessage(ChatColor.GOLD
                + "/Battlekit bestofreset <kit name> - (whether arenas reset between rounds)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit boxing <kit name> - (hit 100 times to kill)");
        player.sendMessage(ChatColor.GOLD
                + "/Battlekit nodamage <kit name> - (hit but deal no damage, e.g. for sumo)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit pearlcooldown <kit name> <seconds | -1 | 0>");
        player.sendMessage(ChatColor.GOLD
                + "/Battlekit blockdisappear <kit name> <seconds | 0> - (blocks disappear after x seconds)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit autotnt <kit name> (TNT ignites automatically)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit tntjumps <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit shootfireballs <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit fireballjumps <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit nofalldamage <kit name>");
        player.sendMessage(ChatColor.GOLD + "/Battlekit killregen <kit name> (reset inventory and health on kill)");
        player.sendMessage(ChatColor.GOLD + "/Battlekit crafting <kit name> (allow crafting in kit)");
        player.sendMessage(ChatColor.RED + "NEW: /battlekit saturation <kit name> <level>");
        player.sendMessage(ChatColor.RED + "NEW: Create a random queue kit by having 'randomkit' in the kit name");
        if (!ItemStackUtil.getAllowBedExplosion()) {
            return;
        }

        player.sendMessage(ChatColor.RED + "NEW: /Battlekit explosivebeds <kit name> <radius> <allow-fire>");
    }

    private boolean listKits(CommandSender sender, Player player) {
        if (this.plugin.kits.size() == 0) {
            player.sendMessage(ChatColor.RED + "No kits found!");
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "BattleKit List - Total Kits: " + this.plugin.kits.size());
        for (BattleKit kit : this.plugin.kits) {
            sender.sendMessage(ChatColor.YELLOW + "- " + kit.getName()
                    + ChatColor.RESET + "(" + ChatColor.RESET + kit.getFancyName() + ChatColor.RESET + ")");
        }
        return true;
    }



    private void refreshOnlineKit(UUID playerId, PlayerKits playerKits) {
        Player targetPlayer = Bukkit.getPlayer(playerId);
        if (targetPlayer != null) {
            this.plugin.getPlayerKitsHandler().setPlayerKits(targetPlayer, playerKits);
        }
    }
}
