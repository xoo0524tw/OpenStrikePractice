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

    public StrikePracticeCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(final CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length == 2 && var1 instanceof Player && var4[0].equalsIgnoreCase("ffabot")) {
            Player var5 = (Player) var1;
            Fight var6 = AbstractFight.getCurrentFight(var5);
            if (var6 instanceof FFAFight) {
                var1.sendMessage("Spawning...");
                CitizensNPC var7 = new CitizensNPC("Botti", "Botti", var6.getArena().getLoc2());
                var7.startCombatTask(
                        Collections.singletonList(var5.getUniqueId()),
                        var6,
                        CitizensNPC.Difficulty.HARD,
                        StrikePractice.getAPI().getKit(var4[1]));
            } else {
                var1.sendMessage("You're not in a ffa fight");
            }
        }
        if (var4.length == 1) {
            if (var4[0].equalsIgnoreCase("reload") || var4[0].equalsIgnoreCase("rl")) {
                var1.sendMessage(
                        ChatColor.RED
                                + ""
                                + ChatColor.BOLD
                                + "WARNING! Reloading is not recommended. You might need to relog or/and restart to make all features work again.");
                long var51 = System.currentTimeMillis();
                Bukkit.getPluginManager().disablePlugin(this.plugin);
                Bukkit.getPluginManager().enablePlugin(this.plugin);
                long var75 = System.currentTimeMillis();
                var1.sendMessage(
                        ChatColor.GOLD
                                + "StrikePractice was reloaded in "
                                + (var75 - var51)
                                + " ms.");
                return true;
            }
            if (!var4[0].equalsIgnoreCase("reloadmessages")
                    && !var4[0].equalsIgnoreCase("reloadmsgs")) {
                if (var4[0].equalsIgnoreCase("arenasworld")) {
                    if (var1 instanceof Player) {
                        var1.sendMessage(ChatColor.GOLD + "Teleporting to the arenas world...");
                        ((Player) var1)
                                .teleport(
                                        new Location(
                                                Bukkit.getWorld(StrikePractice.stackArenasWorld),
                                                0.0,
                                                10.0,
                                                0.0));
                    }
                } else if (!var4[0].equalsIgnoreCase("debug")
                        && !var4[0].equalsIgnoreCase("trace")) {
                    if (var4[0].equalsIgnoreCase("setlobby") && var1 instanceof Player) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "lobby",
                                        new SerializableLocation(((Player) var1).getLocation())
                                                .toString());
                        this.plugin.saveConfig();
                        this.plugin.practiceUtils.updateLobby();
                        var1.sendMessage(ChatColor.GOLD + "You have set the new lobby!");
                        String var50 =
                                this.plugin
                                        .getConfiguration()
                                        .getString("player-spawn-hider.spawn-corner1");
                        String var62 =
                                this.plugin
                                        .getConfiguration()
                                        .getString("player-spawn-hider.spawn-corner2");
                        if (var50 == null) {
                            this.plugin
                                    .getConfiguration()
                                    .set(
                                            "player-spawn-hider.spawn-corner1",
                                            new SerializableLocation(
                                                            this.plugin
                                                                    .practiceUtils
                                                                    .getLobby()
                                                                    .clone()
                                                                    .add(100.0, 100.0, 100.0))
                                                    .toString());
                            this.plugin.saveConfig();
                        }
                        if (var62 == null) {
                            this.plugin
                                    .getConfiguration()
                                    .set(
                                            "player-spawn-hider.spawn-corner2",
                                            new SerializableLocation(
                                                            this.plugin
                                                                    .practiceUtils
                                                                    .getLobby()
                                                                    .clone()
                                                                    .add(-100.0, -100.0, -100.0))
                                                    .toString());
                            this.plugin.saveConfig();
                        }
                    } else if (var4[0].equalsIgnoreCase("block") && var1 instanceof Player) {
                        Player var49 = (Player) var1;
                        var49.getLocation().add(0.0, -1.0, 0.0).getBlock().setType(Material.GLASS);
                        var49.teleport(
                                var49.getLocation().getBlock().getLocation().add(0.5, 1.0, 0.5));
                    } else if (var4[0].equalsIgnoreCase("setediting") && var1 instanceof Player) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "editing-place",
                                        new SerializableLocation(((Player) var1).getLocation())
                                                .toString());
                        this.plugin.saveConfig();
                        var1.sendMessage(ChatColor.GOLD + "You have set the new editing place!");
                    } else if (var4[0].equalsIgnoreCase("savekits")) {
                        this.plugin.getFileManager().saveKits();
                        var1.sendMessage(ChatColor.GOLD + "Kits have been saved!");
                    } else if (var4[0].equalsIgnoreCase("placeholders")) {
                        new PlaceholderCommand().handle(var1);
                    } else if (var4[0].equalsIgnoreCase("savearenas")) {
                        this.plugin.getArenasManager().saveArenas();
                        var1.sendMessage(ChatColor.GOLD + "Arenas have been saved!");
                    } else if (var4[0].equalsIgnoreCase("savelanguageitems")) {
                        this.plugin.getFileManager().saveLanguageItems();
                        var1.sendMessage(ChatColor.GOLD + "Languageitems have been saved!");
                    } else if (var4[0].equalsIgnoreCase("savespawnitems")) {
                        this.plugin.getFileManager().saveSpawnItems();
                        var1.sendMessage(ChatColor.GOLD + "Spawnitems have been saved!");
                    } else if (var4[0].equalsIgnoreCase("flatfiletomysql")) {
                        if (!this.plugin.isMySQL || !this.plugin.mySQL.connected) {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "MySQL must be enabled and working to use that command!");
                            return true;
                        }
                        final Location var44 =
                                var1 instanceof Player ? ((Entity) var1).getLocation() : null;
                        if (var1 instanceof Player) {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "Move to cancel! Starting convertion in 5 seconds!");
                        } else {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "Starting convertion in 5 seconds. Stop the server immediately to cancel!");
                        }
                        (new BukkitRunnable() {

                                    public void run() {
                                        if (var1 != null) {
                                            if (var44 == null
                                                    || var44.distance(((Player) var1).getLocation())
                                                            < 1.0) {
                                                var1.sendMessage(
                                                        StrikePracticeCommand.this.plugin
                                                                        .getPrefix()
                                                                + ChatColor.RED
                                                                + "Convertion starting... You may disconnect from the server now.");
                                                (new BukkitRunnable() {

                                                            public void run() {
                                                                int var1x = 0;
                                                                long var2 =
                                                                        System.currentTimeMillis();
                                                                long var4 =
                                                                        System.currentTimeMillis();
                                                                File var6 =
                                                                        new File(
                                                                                StrikePracticeCommand
                                                                                        .this
                                                                                        .plugin
                                                                                        .getDataFolder(),
                                                                                "playerdata");
                                                                var6.mkdirs();
                                                                List var7 = Stats.allStatsColumns();
                                                                File[] var8 = var6.listFiles();
                                                                if (var1 != null) {
                                                                    var1.sendMessage(
                                                                            StrikePracticeCommand
                                                                                            .this
                                                                                            .plugin
                                                                                            .getPrefix()
                                                                                    + ChatColor
                                                                                            .YELLOW
                                                                                    + "Converting total of "
                                                                                    + ChatColor.GOLD
                                                                                    + var8.length
                                                                                    + ChatColor
                                                                                            .YELLOW
                                                                                    + " files. This might take a while.");
                                                                }
                                                                FlatFileDatabaseQuerier var9 =
                                                                        new FlatFileDatabaseQuerier(
                                                                                StrikePracticeCommand
                                                                                        .this
                                                                                        .plugin);
                                                                var9.initialize();
                                                                for (File var13 : var8) {
                                                                    try {
                                                                        if (var13.getName()
                                                                                .endsWith(".yml")) {
                                                                            UUID var14 =
                                                                                    UUID.fromString(
                                                                                            var13.getName()
                                                                                                    .replace(
                                                                                                            ".yml",
                                                                                                            ""));
                                                                            for (String var16 :
                                                                                    (Iterable<
                                                                                                    String>)
                                                                                            (var7)) {
                                                                                int var17 =
                                                                                        var9
                                                                                                .getStat(
                                                                                                        var14,
                                                                                                        var16);
                                                                                StrikePracticeCommand
                                                                                        .this
                                                                                        .plugin
                                                                                        .getDatabaseManager()
                                                                                        .saveStat(
                                                                                                var14,
                                                                                                var16,
                                                                                                var17);
                                                                            }
                                                                            if (++var1x % 10 == 0
                                                                                    && var4 + 10000L
                                                                                            < System
                                                                                                    .currentTimeMillis()) {
                                                                                var4 =
                                                                                        System
                                                                                                .currentTimeMillis();
                                                                                if (var1 != null) {
                                                                                    double var24 =
                                                                                            var1x
                                                                                                    / var8.length
                                                                                                    * 100;
                                                                                    long var25 =
                                                                                            var8.length
                                                                                                    / var1x
                                                                                                    * (System
                                                                                                                    .currentTimeMillis()
                                                                                                            - var2);
                                                                                    long var19 =
                                                                                            var25
                                                                                                    / 1000L
                                                                                                    % 60L;
                                                                                    long var21 =
                                                                                            (var25
                                                                                                            - var19)
                                                                                                    / 1000L
                                                                                                    / 60L;
                                                                                    var1
                                                                                            .sendMessage(
                                                                                                    StrikePracticeCommand
                                                                                                                    .this
                                                                                                                    .plugin
                                                                                                                    .getPrefix()
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + "Converting files "
                                                                                                            + ChatColor
                                                                                                                    .GOLD
                                                                                                            + var1x
                                                                                                            + "/"
                                                                                                            + var8.length
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + ". "
                                                                                                            + ChatColor
                                                                                                                    .GOLD
                                                                                                            + var24
                                                                                                            + "%"
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + "ready. Estimated time remaining: "
                                                                                                            + ChatColor
                                                                                                                    .GOLD
                                                                                                            + var21
                                                                                                            + " minutes and "
                                                                                                            + var19
                                                                                                            + " seconds"
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + ".");
                                                                                }
                                                                            }
                                                                        }
                                                                    } catch (Exception var23) {
                                                                    }
                                                                }
                                                                var1.sendMessage(
                                                                        StrikePracticeCommand.this
                                                                                        .plugin
                                                                                        .getPrefix()
                                                                                + ChatColor.RED
                                                                                + "File convertion successfully finished!");
                                                            }
                                                        })
                                                        .runTaskAsynchronously(
                                                                StrikePracticeCommand.this.plugin);
                                            }
                                            if (var1 != null
                                                    && var44 != null
                                                    && var44.distance(((Player) var1).getLocation())
                                                            > 1.0) {
                                                var1.sendMessage(
                                                        StrikePracticeCommand.this.plugin
                                                                        .getPrefix()
                                                                + ChatColor.RED
                                                                + "Convertion cancelled because you moved!");
                                            }
                                        }
                                    }
                                })
                                .runTaskLater(this.plugin, 100L);
                    } else if (var4[0].equalsIgnoreCase("mysqltoflatfile")) {
                        if (!this.plugin.isMySQL || !this.plugin.mySQL.connected) {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "MySQL must be enabled and working to use that command!");
                            return true;
                        }
                        final Location var45 =
                                var1 instanceof Player ? ((Entity) var1).getLocation() : null;
                        if (var1 instanceof Player) {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "Move to cancel! Starting convertion in 5 seconds!");
                        } else {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "Starting convertion in 5 seconds. Stop the server immediately to cancel!");
                        }
                        (new BukkitRunnable() {

                                    public void run() {
                                        if (var1 != null) {
                                            if (var45 == null
                                                    || var45.distance(((Player) var1).getLocation())
                                                            < 1.0) {
                                                var1.sendMessage(
                                                        StrikePracticeCommand.this.plugin
                                                                        .getPrefix()
                                                                + ChatColor.RED
                                                                + "Convertion starting... You may disconnect from the server now.");
                                                (new BukkitRunnable() {

                                                            public void run() {
                                                                int var1x = 0;
                                                                long var2 =
                                                                        System.currentTimeMillis();
                                                                long var4 =
                                                                        System.currentTimeMillis();
                                                                File var6 =
                                                                        new File(
                                                                                StrikePracticeCommand
                                                                                        .this
                                                                                        .plugin
                                                                                        .getDataFolder(),
                                                                                "playerdata");
                                                                var6.mkdirs();
                                                                List var7 = Stats.allStatsColumns();
                                                                File[] var8 = var6.listFiles();
                                                                if (var1 != null) {
                                                                    var1.sendMessage(
                                                                            StrikePracticeCommand
                                                                                            .this
                                                                                            .plugin
                                                                                            .getPrefix()
                                                                                    + ChatColor
                                                                                            .YELLOW
                                                                                    + "Converting total of "
                                                                                    + ChatColor.GOLD
                                                                                    + var8.length
                                                                                    + ChatColor
                                                                                            .YELLOW
                                                                                    + " files. This might take a while.");
                                                                }
                                                                FlatFileDatabaseQuerier var9 =
                                                                        new FlatFileDatabaseQuerier(
                                                                                StrikePracticeCommand
                                                                                        .this
                                                                                        .plugin);
                                                                var9.initialize();
                                                                for (File var13 : var8) {
                                                                    try {
                                                                        if (var13.getName()
                                                                                .endsWith(".yml")) {
                                                                            UUID var14 =
                                                                                    UUID.fromString(
                                                                                            var13.getName()
                                                                                                    .replace(
                                                                                                            ".yml",
                                                                                                            ""));
                                                                            for (String var16 :
                                                                                    (Iterable<
                                                                                                    String>)
                                                                                            (var7)) {
                                                                                int var17 =
                                                                                        StrikePracticeCommand
                                                                                                .this
                                                                                                .plugin
                                                                                                .getDatabaseManager()
                                                                                                .getStat(
                                                                                                        var14,
                                                                                                        var16);
                                                                                var9.saveStat(
                                                                                        var14,
                                                                                        var16,
                                                                                        var17);
                                                                            }
                                                                            if (++var1x % 10 == 0
                                                                                    && var4 + 10000L
                                                                                            < System
                                                                                                    .currentTimeMillis()) {
                                                                                var4 =
                                                                                        System
                                                                                                .currentTimeMillis();
                                                                                if (var1 != null) {
                                                                                    double var24 =
                                                                                            var1x
                                                                                                    / var8.length
                                                                                                    * 100;
                                                                                    long var25 =
                                                                                            var8.length
                                                                                                    / var1x
                                                                                                    * (System
                                                                                                                    .currentTimeMillis()
                                                                                                            - var2);
                                                                                    long var19 =
                                                                                            var25
                                                                                                    / 1000L
                                                                                                    % 60L;
                                                                                    long var21 =
                                                                                            (var25
                                                                                                            - var19)
                                                                                                    / 1000L
                                                                                                    / 60L;
                                                                                    var1
                                                                                            .sendMessage(
                                                                                                    StrikePracticeCommand
                                                                                                                    .this
                                                                                                                    .plugin
                                                                                                                    .getPrefix()
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + "Converting files "
                                                                                                            + ChatColor
                                                                                                                    .GOLD
                                                                                                            + var1x
                                                                                                            + "/"
                                                                                                            + var8.length
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + ". "
                                                                                                            + ChatColor
                                                                                                                    .GOLD
                                                                                                            + var24
                                                                                                            + "%"
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + "ready. Estimated time remaining: "
                                                                                                            + ChatColor
                                                                                                                    .GOLD
                                                                                                            + var21
                                                                                                            + " minutes and "
                                                                                                            + var19
                                                                                                            + " seconds"
                                                                                                            + ChatColor
                                                                                                                    .YELLOW
                                                                                                            + ".");
                                                                                }
                                                                            }
                                                                        }
                                                                    } catch (Exception var23) {
                                                                    }
                                                                }
                                                                var1.sendMessage(
                                                                        StrikePracticeCommand.this
                                                                                        .plugin
                                                                                        .getPrefix()
                                                                                + ChatColor.RED
                                                                                + "File convertion successfully finished!");
                                                                var1.sendMessage(
                                                                        ChatColor.RED
                                                                                + "Disabling MySQL now!");
                                                                StrikePracticeCommand.this.plugin
                                                                        .mySQL.close();
                                                                StrikePracticeCommand.this
                                                                                .plugin
                                                                                .mySQL =
                                                                        null;
                                                                StrikePracticeCommand.this
                                                                                .plugin
                                                                                .isMySQL =
                                                                        false;
                                                                StrikePracticeCommand.this
                                                                        .plugin
                                                                        .getConfiguration()
                                                                        .set(
                                                                                "database.mysql",
                                                                                false);
                                                                StrikePracticeCommand.this.plugin
                                                                        .saveConfig();
                                                                var1.sendMessage(
                                                                        ChatColor.RED
                                                                                + "MySQL disabled!");
                                                            }
                                                        })
                                                        .runTaskAsynchronously(
                                                                StrikePracticeCommand.this.plugin);
                                            }
                                            if (var1 != null
                                                    && var45 != null
                                                    && !(var45.distance(
                                                                    ((Player) var1).getLocation())
                                                            < 1.0)) {
                                                var1.sendMessage(
                                                        StrikePracticeCommand.this.plugin
                                                                        .getPrefix()
                                                                + ChatColor.RED
                                                                + "Convertion cancelled because you moved!");
                                            }
                                        }
                                    }
                                })
                                .runTaskLater(this.plugin, 100L);
                    } else if (var4[0].equalsIgnoreCase("savedata")) {
                        var1.sendMessage(ChatColor.RED + "Saving player data...");
                        for (Player var60 : Bukkit.getOnlinePlayers()) {
                            try {
                                PlayerSettings.getPlayerSettings(var60).save();
                                DefaultPlayerStats var73 =
                                        DefaultPlayerStats.getStats(var60.getUniqueId(), false);
                                if (var73 != null) {
                                    var73.save(false);
                                }
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var60)
                                        .savePlayerKitsToFile();
                            } catch (Exception var14) {
                                var1.sendMessage(
                                        ChatColor.RED
                                                + "Error occurred while saving "
                                                + var60.getName()
                                                + "'s data, check console for the error.");
                                var14.printStackTrace();
                            }
                        }
                        TopStatsCache.loadTopStats();
                        var1.sendMessage(ChatColor.GREEN + "Saving completed!");
                    } else if (var4[0].equalsIgnoreCase("totalfights")) {
                        for (BattleKit var61 : this.plugin.kits) {
                            var1.sendMessage(
                                    ChatColor.BLUE
                                            + var61.getFancyName()
                                            + ChatColor.BLUE
                                            + " ("
                                            + var61.getName()
                                            + ChatColor.RESET
                                            + ChatColor.BLUE
                                            + "): "
                                            + ChatColor.GREEN
                                            + this.plugin
                                                    .getFileManager()
                                                    .getFightsConfig()
                                                    .getInt(var61.getName()));
                        }
                    } else if (var4[0].equalsIgnoreCase("findarena") && var1 instanceof Player) {
                        double var48 = 500.0;
                        Arena var74 = null;
                        Arena var80 = null;
                        Location var83 = ((Entity) var1).getLocation();
                        for (Arena var88 : this.plugin.getArenasManager().getArenas()) {
                            if (var88.getCenter() != null
                                    && var88.getLoc1() != null
                                    && var88.getLoc2() != null) {
                                if (var88.getCorner1() != null
                                        && var88.getCorner2() != null
                                        && LocationUtil.isInsideRegion(
                                                var83, var88.getCorner1(), var88.getCorner2())) {
                                    var1.sendMessage(
                                            ChatColor.GOLD
                                                    + "Inside arena corners of "
                                                    + var88.getName());
                                }
                                if (var88.getCenter() != null
                                        && var88.getCenter()
                                                .getWorld()
                                                .getName()
                                                .equals(var83.getWorld().getName())) {
                                    double var89 = var88.getCenter().distance(var83);
                                    if (var89 < var48) {
                                        var48 = var89;
                                        var80 = var74;
                                        var74 = var88;
                                    }
                                }
                            } else {
                                var1.sendMessage(
                                        var88.getName() + " is missing pos1, pos2 or the center");
                            }
                        }
                        if (var74 == null) {
                            var1.sendMessage(ChatColor.RED + "Couldn't find any arena...");
                        } else {
                            var1.sendMessage(
                                    ChatColor.GREEN
                                            + "Closest arena: "
                                            + var74.getName()
                                            + ", distance to center: "
                                            + FormatUtils.toTwoDecimals(var48));
                        }
                        if (var80 != null) {
                            double var86 =
                                    var80.getCenter().distance(((Player) var1).getLocation());
                            if (var86 < 300.0) {
                                boolean var90 = var86 < 50.0;
                                var1.sendMessage(
                                        (var90 ? ChatColor.RED : ChatColor.GRAY)
                                                + "Second closest arena: "
                                                + var80.getName()
                                                + ", distance to center: "
                                                + FormatUtils.toTwoDecimals(var86));
                            }
                        }
                    } else if (var4[0].equalsIgnoreCase("spawncorner1")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "player-spawn-hider.spawn-corner1",
                                        new SerializableLocation(((Player) var1).getLocation())
                                                .toString());
                        this.plugin.saveConfig();
                        var1.sendMessage(ChatColor.BLUE + "Spawncorner1 set!");
                    } else if (var4[0].equalsIgnoreCase("spawncorner2")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "player-spawn-hider.spawn-corner2",
                                        new SerializableLocation(((Player) var1).getLocation())
                                                .toString());
                        this.plugin.saveConfig();
                        var1.sendMessage(ChatColor.BLUE + "Spawncorner2 set!");
                    } else if (var4[0].equalsIgnoreCase("goldenhead")) {
                        if (var1 instanceof Player) {
                            var1.sendMessage(ChatColor.GREEN + "Giving a golden head!");
                            ((Player) var1)
                                    .getInventory()
                                    .addItem(new ItemStack[] {GoldenHeads.goldenHeadItem()});
                        }
                    } else if ((var4[0].equalsIgnoreCase("position")
                                    || var4[0].equalsIgnoreCase("pos")
                                    || var4[0].equalsIgnoreCase("loc"))
                            && var1 instanceof Player) {
                        var1.sendMessage(
                                ChatColor.GOLD
                                        + "Current position: "
                                        + ChatColor.YELLOW
                                        + new SerializableLocation(((Player) var1).getLocation())
                                                .toReadableString());
                    } else if (var4[0].equalsIgnoreCase("update")
                            || var4[0].equalsIgnoreCase("checkupdate")) {
                        var1.sendMessage(ChatColor.GOLD + "Checking for updates.");
                        SpigotChecker.checkUpdates(
                                var1x -> {
                                    if (var1x) {
                                        var1.sendMessage(ChatColor.RED + "Found a new update:");
                                    } else {
                                        var1.sendMessage(
                                                ChatColor.GREEN + "Didn't find any updates!");
                                    }
                                });
                    } else if (var4[0].equalsIgnoreCase("changelog")) {
                        var1.sendMessage(ChatColor.RED + "Changelog is no longer built-in.");
                        var1.sendMessage(
                                ChatColor.GRAY
                                        + "https://www.spigotmc.org/resources/46906/updates");
                    }
                } else if (!SPDebugger.getDEBUG()) {
                    var1.sendMessage(
                            ChatColor.GREEN
                                    + "Debug mode enabled (you will see more messages in the console).");
                    SPDebugger.setDEBUG(true);
                    if (var4[0].equalsIgnoreCase("trace")) {
                        var1.sendMessage(
                                ChatColor.RED
                                        + "Trace mode enabled (you will see A LOT of messages in the console).");
                        SPDebugger.setTRACE(true);
                    }
                } else {
                    var1.sendMessage(ChatColor.RED + "Debug/trace mode disabled.");
                    SPDebugger.setDEBUG(false);
                    SPDebugger.setTRACE(false);
                }
                return true;
            } else {
                long var43 = System.currentTimeMillis();
                this.plugin.getFileManager().reloadMessages();
                this.plugin.getFileManager().reloadMisc();
                this.plugin.getFileManager().reloadScoreboard();
                ScoreboardManager.reload(this.plugin);
                long var72 = System.currentTimeMillis();
                var1.sendMessage(
                        ChatColor.GOLD
                                + "messages.yml, misc.yml and scoreboard.yml reloaded in "
                                + (var72 - var43)
                                + " ms.");
                return true;
            }
        } else if (var4.length >= 2 && var4[0].equalsIgnoreCase("flat") && var1 instanceof Player) {
            Player var42 = (Player) var1;
            int var59 = Integer.parseInt(var4[1]);
            Location var71 = var42.getLocation();
            int var79 = -var59 / 2;
            Material var82 =
                    var4.length > 2 && Material.getMaterial(var4[2].toUpperCase()) != null
                            ? Material.getMaterial(var4[2].toUpperCase())
                            : Material.GLASS;
            for (int var84 = 0; var84 < var59; var84++) {
                for (int var87 = 0; var87 < var59; var87++) {
                    var71.clone().add(var79 + var84, 0.0, var79 + var87).getBlock().setType(var82);
                }
            }
            var1.sendMessage(ChatColor.GREEN + "Done!");
            return true;
        } else if (var4.length == 2 && var4[0].equalsIgnoreCase("getconfig")) {
            Object var41 = this.plugin.getConfiguration().get(var4[1]);
            if (var41 == null) {
                var1.sendMessage(ChatColor.RED + "Config path not found: " + var4[1]);
            } else {
                var1.sendMessage(ChatColor.YELLOW + var4[1] + ": " + ChatColor.GOLD + var41);
            }
            return true;
        } else if (var4.length == 3 && var4[0].equalsIgnoreCase("setconfig")) {
            Serializable var40 = var4[2];
            try {
                var40 = Boolean.parseBoolean(var4[2]);
            } catch (Exception var16) {
            }
            try {
                var40 = Double.parseDouble(var4[2]);
            } catch (Exception var15) {
            }
            this.plugin.getConfiguration().set(var4[1], var40);
            this.plugin.saveConfig();
            var1.sendMessage(ChatColor.YELLOW + "Config updated:");
            var1.sendMessage(var4[1] + ": " + var4[2]);
            return true;
        } else if (var4.length <= 1
                || !var4[0].equalsIgnoreCase("placeholder") && !var4[0].equalsIgnoreCase("ph")) {
            if (var4.length > 1 && var4[0].equalsIgnoreCase("resetelo")) {
                BattleKit var39 = BattleKit.getKit(var4[1]);
                if (var39 != null && var39.isElo()) {
                    var1.sendMessage(ChatColor.RED + "Resetting stats... This might take a while");
                    Scheduler.runAsync(
                            () -> {
                                String var2x = Stats.eloColumn(var39);
                                for (Player var4x : Bukkit.getOnlinePlayers()) {
                                    DefaultPlayerStats var5x =
                                            DefaultPlayerStats.getStats(var4x.getUniqueId());
                                    if (var5x != null) {
                                        Map var6x = var5x.getPlayerElos();
                                        if (var6x.containsKey(var2x)) {
                                            var6x.put(var2x, DatabaseManager.startingElo);
                                            var5x.save(true);
                                        }
                                    }
                                }
                                for (OfflinePlayer var12x : Bukkit.getOfflinePlayers()) {
                                    DefaultPlayerStats var7x =
                                            DefaultPlayerStats.getStats(
                                                    var12x.getUniqueId(), false, false);
                                    if (var7x != null) {
                                        Map var8x = var7x.getPlayerElos();
                                        if (var8x.containsKey(var2x)) {
                                            var8x.put(var2x, DatabaseManager.startingElo);
                                            var7x.save(true);
                                        }
                                    }
                                }
                                if (var1 != null) {
                                    var1.sendMessage(
                                            ChatColor.GREEN
                                                    + var39.getName()
                                                    + "'s elos have been reset.");
                                }
                                if (Bukkit.getConsoleSender() != var1) {
                                    Bukkit.getLogger()
                                            .info(
                                                    var39.getName()
                                                            + "'s elos have been reset by "
                                                            + var1.getName());
                                }
                            });
                } else {
                    var1.sendMessage(
                            ChatColor.RED + "The kit was not found or is not a ranked kit!");
                }
                return true;
            } else if (var4.length > 1 && var4[0].equalsIgnoreCase("resetstats")) {
                String var38 = var4.length > 2 ? var4[2] : "all";
                Bukkit.getLogger().info("Logging information while resetting stats:");
                var1.sendMessage(ChatColor.RED + "Loading player profile...");
                if (var1 != Bukkit.getConsoleSender()) {
                    Bukkit.getLogger().info(ChatColor.RED + "Loading player profile...");
                }
                Scheduler.runAsync(
                        () -> {
                            OfflinePlayer var3x = Bukkit.getOfflinePlayer(var4[1]);
                            if (var3x.hasPlayedBefore()) {
                                var1.sendMessage(ChatColor.RED + "Resetting stats...");
                                if (var1 != Bukkit.getConsoleSender()) {
                                    Bukkit.getLogger().info(ChatColor.RED + "Resetting stats...");
                                }
                                DefaultPlayerStats var4x =
                                        DefaultPlayerStats.getStats(
                                                var3x.getUniqueId(), true, false);
                                for (Entry var6x : var4x.getPlayerElos().entrySet()) {
                                    if (var38.equalsIgnoreCase("any")
                                            || var38.equalsIgnoreCase("all")
                                            || var38.equalsIgnoreCase("elo")
                                            || var38.equalsIgnoreCase((String) var6x.getKey())) {
                                        var1.sendMessage(
                                                ChatColor.RED
                                                        + (String) var6x.getKey()
                                                        + "= old: "
                                                        + var6x.getValue()
                                                        + ", new: "
                                                        + DatabaseManager.startingElo);
                                        if (var1 != Bukkit.getConsoleSender()) {
                                            Bukkit.getLogger()
                                                    .info(
                                                            ChatColor.RED
                                                                    + (String) var6x.getKey()
                                                                    + "= old: "
                                                                    + var6x.getValue()
                                                                    + ", new: "
                                                                    + DatabaseManager.startingElo);
                                        }
                                        var4x.getPlayerElos()
                                                .put(
                                                        (String) var6x.getKey(),
                                                        DatabaseManager.startingElo);
                                    }
                                }
                                if (var38.equalsIgnoreCase("any")
                                        || var38.equalsIgnoreCase("all")
                                        || var38.equalsIgnoreCase("kills")) {
                                    var1.sendMessage(
                                            ChatColor.RED
                                                    + "Kills= old: "
                                                    + var4x.getKills()
                                                    + ", new: "
                                                    + 0);
                                    if (var1 != Bukkit.getConsoleSender()) {
                                        Bukkit.getLogger()
                                                .info(
                                                        ChatColor.RED
                                                                + "Kills= old: "
                                                                + var4x.getKills()
                                                                + ", new: "
                                                                + 0);
                                    }
                                    var4x.setKills(0);
                                }
                                if (var38.equalsIgnoreCase("any")
                                        || var38.equalsIgnoreCase("all")
                                        || var38.equalsIgnoreCase("deaths")) {
                                    var1.sendMessage(
                                            ChatColor.RED
                                                    + "Deaths= old: "
                                                    + var4x.getDeaths()
                                                    + ", new: "
                                                    + 0);
                                    if (var1 != Bukkit.getConsoleSender()) {
                                        Bukkit.getLogger()
                                                .info(
                                                        ChatColor.RED
                                                                + "Deaths= old: "
                                                                + var4x.getDeaths()
                                                                + ", new: "
                                                                + 0);
                                    }
                                    var4x.setDeaths(0);
                                }
                                if (var38.equalsIgnoreCase("any")
                                        || var38.equalsIgnoreCase("all")
                                        || var38.toLowerCase().contains("party")) {
                                    var1.sendMessage(
                                            ChatColor.RED
                                                    + "Party Wins= old: "
                                                    + var4x.getPartyVsPartyWins()
                                                    + ", new: "
                                                    + 0);
                                    if (var1 != Bukkit.getConsoleSender()) {
                                        Bukkit.getLogger()
                                                .info(
                                                        ChatColor.RED
                                                                + "Party Wins= old: "
                                                                + var4x.getPartyVsPartyWins()
                                                                + ", new: "
                                                                + 0);
                                    }
                                    var4x.setPartyVsPartyWins(0);
                                }
                                if (var38.equalsIgnoreCase("any")
                                        || var38.equalsIgnoreCase("all")
                                        || var38.equalsIgnoreCase("brackets")) {
                                    var1.sendMessage(
                                            ChatColor.RED
                                                    + "Brackets Wins= old: "
                                                    + var4x.getBracketsWins()
                                                    + ", new: "
                                                    + 0);
                                    if (var1 != Bukkit.getConsoleSender()) {
                                        Bukkit.getLogger()
                                                .info(
                                                        ChatColor.RED
                                                                + "Brackets Wins= old: "
                                                                + var4x.getBracketsWins()
                                                                + ", new: "
                                                                + 0);
                                    }
                                    var4x.setBracketsWins(0);
                                }
                                if (var38.equalsIgnoreCase("any")
                                        || var38.equalsIgnoreCase("all")
                                        || var38.equalsIgnoreCase("lms")) {
                                    var1.sendMessage(
                                            ChatColor.RED
                                                    + "LMS Wins= old: "
                                                    + var4x.getLMSWins()
                                                    + ", new: "
                                                    + 0);
                                    if (var1 != Bukkit.getConsoleSender()) {
                                        Bukkit.getLogger()
                                                .info(
                                                        ChatColor.RED
                                                                + "LMS Wins= old: "
                                                                + var4x.getLMSWins()
                                                                + ", new: "
                                                                + 0);
                                    }
                                    var4x.setLmsWins(0);
                                }
                                var1.sendMessage(ChatColor.RED + "Saving stats...");
                                if (var1 != Bukkit.getConsoleSender()) {
                                    Bukkit.getLogger().info(ChatColor.RED + "Saving stats...");
                                }
                                var4x.save();
                                var1.sendMessage(
                                        ChatColor.RED
                                                + var3x.getName()
                                                + "(UUID"
                                                + var3x.getUniqueId()
                                                + ") '"
                                                + var38
                                                + "' stats have been reset!");
                                Bukkit.getLogger()
                                        .info(
                                                var1.getName()
                                                        + " has reset "
                                                        + var3x.getName()
                                                        + "(UUID"
                                                        + var3x.getUniqueId()
                                                        + ")'s stats: "
                                                        + var38);
                            } else {
                                var1.sendMessage(
                                        ChatColor.RED
                                                + "That player has not played on this server!");
                            }
                        });
                return true;
            } else {
                if (var4.length > 1 && var1 instanceof Player) {
                    if (var4[0].equalsIgnoreCase("rename")
                            || var4[0].equalsIgnoreCase("renamehand")) {
                        Player var37 = (Player) var1;
                        ItemStack var58 = var37.getItemInHand();
                        if (!ItemStackUtil.isValid(var58)) {
                            var1.sendMessage(ChatColor.RED + "Hold something in your hand.");
                            return true;
                        } else {
                            ItemStack var70 = var37.getItemInHand();
                            ItemMeta var78 = var70.getItemMeta();
                            var78.setDisplayName(
                                    CommonUtil.translateColors(var4[1].replace("_", " ")));
                            var70.setItemMeta(var78);
                            var37.getInventory().setItemInHand(var70);
                            var37.updateInventory();
                            var1.sendMessage(
                                    ChatColor.GOLD + "The item in your hand has been renamed!");
                            return true;
                        }
                    }
                    if (var4[0].toLowerCase().contains("airhorizontal")) {
                        if (this.plugin.getKnockbackManager() == null) {
                            var1.sendMessage(
                                    ChatColor.RED + "Knockback is not enabled in the config!");
                            return true;
                        }
                        double var36;
                        try {
                            var36 = Double.parseDouble(var4[1]);
                        } catch (IllegalArgumentException var17) {
                            var1.sendMessage(ChatColor.RED + "That's not a number!");
                            return true;
                        }
                        KnockbackValues var69 =
                                this.plugin
                                        .getKnockbackManager()
                                        .getKnockback(var4[0].replace("airhorizontal", ""));
                        var69.setAirHorizontal(var36);
                        var69.save();
                        var1.sendMessage(ChatColor.GREEN + "KB set: " + var36);
                        return true;
                    }
                    if (var4[0].toLowerCase().contains("airvertical")) {
                        if (this.plugin.getKnockbackManager() == null) {
                            var1.sendMessage(
                                    ChatColor.RED + "Knockback is not enabled in the config!");
                            return true;
                        }
                        double var35;
                        try {
                            var35 = Double.parseDouble(var4[1]);
                        } catch (IllegalArgumentException var18) {
                            var1.sendMessage(ChatColor.RED + "That's not a number!");
                            return true;
                        }
                        KnockbackValues var68 =
                                this.plugin
                                        .getKnockbackManager()
                                        .getKnockback(var4[0].replace("airvertical", ""));
                        var68.setAirVertical(var35);
                        var68.save();
                        var1.sendMessage(ChatColor.GREEN + "KB set: " + var35);
                        return true;
                    }
                    if (var4[0].toLowerCase().contains("horizontal")) {
                        if (this.plugin.getKnockbackManager() == null) {
                            var1.sendMessage(
                                    ChatColor.RED + "Knockback is not enabled in the config!");
                            return true;
                        }
                        double var34;
                        try {
                            var34 = Double.parseDouble(var4[1]);
                        } catch (IllegalArgumentException var19) {
                            var1.sendMessage(ChatColor.RED + "That's not a number!");
                            return true;
                        }
                        KnockbackValues var67 =
                                this.plugin
                                        .getKnockbackManager()
                                        .getKnockback(var4[0].replace("horizontal", ""));
                        var67.setHorizontal(var34);
                        var67.save();
                        var1.sendMessage(ChatColor.GREEN + "KB set: " + var34);
                        return true;
                    }
                    if (var4[0].toLowerCase().contains("vertical")) {
                        if (this.plugin.getKnockbackManager() == null) {
                            var1.sendMessage(
                                    ChatColor.RED + "Knockback is not enabled in the config!");
                            return true;
                        }
                        double var33;
                        try {
                            var33 = Double.parseDouble(var4[1]);
                        } catch (IllegalArgumentException var20) {
                            var1.sendMessage(ChatColor.RED + "That's not a number!");
                            return true;
                        }
                        KnockbackValues var66 =
                                this.plugin
                                        .getKnockbackManager()
                                        .getKnockback(var4[0].replace("vertical", ""));
                        var66.setVertical(var33);
                        var66.save();
                        var1.sendMessage(ChatColor.GREEN + "KB set: " + var33);
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("onlycombo")) {
                        if (this.plugin.getKnockbackManager() == null) {
                            var1.sendMessage(
                                    ChatColor.RED + "Knockback is not enabled in the config!");
                            return true;
                        }
                        this.plugin
                                .getKnockbackManager()
                                .setOnlyCombo(!this.plugin.getKnockbackManager().isOnlyCombo());
                        this.plugin.getKnockbackManager().save();
                        var1.sendMessage(
                                ChatColor.GREEN
                                        + "Only-combo: "
                                        + this.plugin.getKnockbackManager().isOnlyCombo());
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("addmeta")) {
                        String var32 = var4[1];
                        ((Player) var1)
                                .setMetadata(var32, new FixedMetadataValue(this.plugin, true));
                        var1.sendMessage(ChatColor.GREEN + "Meta added: " + var32);
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("removemeta")) {
                        String var31 = var4[1];
                        ((Player) var1).removeMetadata(var31, this.plugin);
                        var1.sendMessage(ChatColor.GREEN + "Meta removed: " + var31);
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("config")) {
                        String var30 = var4[1];
                        var1.sendMessage(var30 + ": " + this.plugin.getConfiguration().get(var30));
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("tempworld")) {
                        String var29 = var4[1];
                        var1.sendMessage(ChatColor.RED + "Creating a temporary world: " + var29);
                        World var57 = new WorldCreator(var29).createWorld();
                        var1.sendMessage(
                                ChatColor.RED
                                        + "The world will be deleted when the plugin is disabled!");
                        ((Player) var1).teleport(var57.getSpawnLocation().add(0.0, 5.0, 0.0));
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("cancel")) {
                        Player var28 = Bukkit.getPlayer(var4[1]);
                        if (var28 == null) {
                            var1.sendMessage(ChatColor.RED + "The player is not online!");
                            return true;
                        }
                        Fight var56 = AbstractFight.getCurrentFight(var28);
                        if (var56 == null) {
                            var1.sendMessage(ChatColor.RED + "The player is not in a match.");
                            return true;
                        }
                        String var65 = "";
                        for (int var76 = 2; var76 < var4.length; var76++) {
                            var65 = var65 + " " + var4[var76];
                        }
                        var1.sendMessage(
                                ChatColor.RED + "Cancelling " + var28.getName() + "'s fight.");
                        var56.forceEnd(
                                var65.length() == 0
                                        ? ChatColor.RED + "The fight was forced to end!"
                                        : CommonUtil.translateColors(var65));
                        for (Player var81 : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(var81, Permission.STAFF)) {
                                var81.sendMessage(
                                        ChatColor.RED
                                                + var1.getName()
                                                + " cancelled "
                                                + var28.getName()
                                                + "'s fight"
                                                + (var65.length() > 0 ? ": " + var65 : "."));
                            }
                        }
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("world")) {
                        World var27 = null;
                        for (World var64 : Bukkit.getWorlds()) {
                            if (var64.getName().equalsIgnoreCase(var4[1])) {
                                var27 = var64;
                            }
                        }
                        if (var27 == null) {
                            var1.sendMessage(ChatColor.RED + "Invalid world!");
                        } else {
                            ((Player) var1).teleport(var27.getSpawnLocation().add(0.0, 5.0, 0.0));
                        }
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("speed")) {
                        try {
                            double var26 = Integer.parseInt(var4[1]);
                            ((Player) var1).setWalkSpeed((float) (var26 / 10.0));
                            ((Player) var1).setFlySpeed((float) (var26 / 10.0));
                        } catch (IllegalArgumentException var21) {
                            var1.sendMessage(ChatColor.YELLOW + "/strikepractice speed <1-10>");
                        }
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("info")) {
                        this.teleportToWorld((Player) var1, var4[1]);
                        return true;
                    }
                }
                if (var4.length == 3) {
                    if (var4[0].equalsIgnoreCase("stackarenas")) {
                        World var25 = Bukkit.getWorld(var4[1]);
                        if (var25 == null) {
                            var1.sendMessage(ChatColor.RED + "That world doesn't exist.");
                        } else if (var25.getPlayers().size() > 0) {
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "Could not unload! The world still has players.");
                        } else {
                            String var54 = var4[2];
                            var1.sendMessage(
                                    ChatColor.BLUE
                                            + "Creating the world "
                                            + var54
                                            + " and stacking arenas in the world "
                                            + var54);
                            this.plugin.getWorldManager().copyWorld(var25, var54);
                        }
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("rollbackelo")
                            || var4[0].equalsIgnoreCase("revive")
                            || var4[0].equalsIgnoreCase("reviveelo")) {
                        Player var24 = Bukkit.getPlayer(var4[1]);
                        if (var24 == null) {
                            Scheduler.runAsync(
                                    () -> {
                                        OfflinePlayer var2x = Bukkit.getOfflinePlayer(var4[1]);
                                        Scheduler.runSync(
                                                () -> {
                                                    if (var1 != null) {
                                                        UUID var3x = null;
                                                        try {
                                                            var3x = UUID.fromString(var4[1]);
                                                        } catch (IllegalArgumentException var12x) {
                                                        }
                                                        if (!var2x.hasPlayedBefore()
                                                                && var3x == null) {
                                                            var1.sendMessage(
                                                                    ChatColor.RED
                                                                            + "That player has not played on this server!");
                                                        } else {
                                                            if (var3x == null) {
                                                                var3x = var2x.getUniqueId();
                                                            }
                                                            int var4x = 0;
                                                            try {
                                                                var4x = Integer.parseInt(var4[2]);
                                                            } catch (
                                                                    IllegalArgumentException
                                                                            var11x) {
                                                                var1.sendMessage(
                                                                        ChatColor.RED
                                                                                + "/sprac rollbackelo <online player:uuid> <number of fights>");
                                                                return;
                                                            }
                                                            if (!Duel.eloFights.containsKey(
                                                                    var3x)) {
                                                                var1.sendMessage(
                                                                        ChatColor.RED
                                                                                + "No recent ranked matchs found!");
                                                                return;
                                                            }
                                                            List var5x = Duel.eloFights.get(var3x);
                                                            var1.sendMessage(
                                                                    ChatColor.RED
                                                                            + "Reviving "
                                                                            + var3x
                                                                            + "'s "
                                                                            + var4x
                                                                            + " previous ranked fights...");
                                                            ListIterator var6x =
                                                                    var5x.listIterator(
                                                                            var5x.size());
                                                            DefaultPlayerStats var7x =
                                                                    DefaultPlayerStats.getStats(
                                                                            var3x, true, false);
                                                            while (var6x.hasPrevious()
                                                                    && var7x != null) {
                                                                var4x--;
                                                                EloChange var8x =
                                                                        (EloChange)
                                                                                var6x.previous();
                                                                int var9x =
                                                                        var7x.getElo(
                                                                                var8x.getKit());
                                                                int var10x =
                                                                        var9x
                                                                                - var8x
                                                                                        .getEloChange();
                                                                var7x.getPlayerElos()
                                                                        .put(
                                                                                Stats.eloColumn(
                                                                                        var8x
                                                                                                .getKit()),
                                                                                var10x);
                                                                var1.sendMessage(
                                                                        ChatColor.GRAY
                                                                                + "Kit: "
                                                                                + var8x.getKit()
                                                                                        .getName()
                                                                                + ", old elo: "
                                                                                + var9x
                                                                                + ", new elo: "
                                                                                + var10x
                                                                                + ", change: "
                                                                                + var8x
                                                                                        .getEloChange());
                                                                if (var4x == 0) {
                                                                    break;
                                                                }
                                                            }
                                                            var1.sendMessage(
                                                                    ChatColor.GREEN
                                                                            + "Done. Saving stats...");
                                                            var7x.save(true);
                                                            var1.sendMessage(
                                                                    ChatColor.GREEN + "Completed!");
                                                        }
                                                    }
                                                });
                                    });
                        } else {
                            UUID var53 = var24.getUniqueId();
                            int var63;
                            try {
                                var63 = Integer.parseInt(var4[2]);
                            } catch (IllegalArgumentException var22) {
                                var1.sendMessage(
                                        ChatColor.RED
                                                + "/sprac rollbackelo <online player:uuid> <number of fights>");
                                return true;
                            }
                            if (!Duel.eloFights.containsKey(var53)) {
                                var1.sendMessage(ChatColor.RED + "No recent ranked matchs found!");
                                return true;
                            }
                            List var8 = Duel.eloFights.get(var53);
                            var1.sendMessage(
                                    ChatColor.RED
                                            + "Reviving "
                                            + var53
                                            + "'s "
                                            + var63
                                            + " previous ranked fights...");
                            ListIterator var9 = var8.listIterator(var8.size());
                            DefaultPlayerStats var10 =
                                    DefaultPlayerStats.getStats(var53, true, false);
                            while (var9.hasPrevious() && var10 != null) {
                                var63--;
                                EloChange var11 = (EloChange) var9.previous();
                                int var12 = var10.getElo(var11.getKit());
                                int var13 = var12 - var11.getEloChange();
                                var10.getPlayerElos().put(Stats.eloColumn(var11.getKit()), var13);
                                var1.sendMessage(
                                        ChatColor.GRAY
                                                + "Kit: "
                                                + var11.getKit().getName()
                                                + ", old elo: "
                                                + var12
                                                + ", new elo: "
                                                + var13
                                                + ", change: "
                                                + var11.getEloChange());
                                if (var63 == 0) {
                                    break;
                                }
                            }
                            var1.sendMessage(ChatColor.GREEN + "Done, saving stats...");
                            var10.save(true);
                            var1.sendMessage(ChatColor.GREEN + "Saving completed!");
                        }
                        return true;
                    }
                }
                var1.sendMessage(
                        ChatColor.GOLD
                                + "StrikePractice - Toppe's PvP Practice Plugin. Version: "
                                + this.plugin.getDescription().getVersion());
                var1.sendMessage(ChatColor.YELLOW + "/sprac setlobby");
                var1.sendMessage(ChatColor.YELLOW + "/sprac setediting");
                var1.sendMessage(ChatColor.YELLOW + "/sprac reload");
                var1.sendMessage(ChatColor.YELLOW + "/sprac reloadmessages");
                var1.sendMessage(ChatColor.YELLOW + "/sprac getconfig <path>");
                var1.sendMessage(ChatColor.YELLOW + "/sprac info <player>");
                var1.sendMessage(ChatColor.YELLOW + "/sprac arenasworld");
                var1.sendMessage(ChatColor.YELLOW + "/sprac renamehand <name>");
                var1.sendMessage(
                        ChatColor.YELLOW
                                + "/sprac savedata|savearenas|savekits|savelanguageitems|savespawnitems");
                var1.sendMessage(ChatColor.YELLOW + "/sprac position");
                var1.sendMessage(ChatColor.YELLOW + "/sprac totalfights");
                var1.sendMessage(ChatColor.YELLOW + "/sprac spawncorner1|spawncorner2");
                var1.sendMessage(ChatColor.YELLOW + "/sprac cancel <player>");
                var1.sendMessage(
                        ChatColor.YELLOW + "/sprac resetelo <kit> (resets everyone's elo)");
                var1.sendMessage(
                        ChatColor.YELLOW
                                + "/sprac resetstats <player> [elo, kitName, deaths, kills, lms, brackets, partywins, all]");
                var1.sendMessage(
                        ChatColor.YELLOW + "/sprac reviveelo <player:uuid> <number of fights>");
                var1.sendMessage(ChatColor.YELLOW + "/sprac goldenhead");
                var1.sendMessage(ChatColor.RED + "NEW: /sprac placeholders - browse placeholders");
                var1.sendMessage(
                        ChatColor.YELLOW + "/sprac placeholder <text> - test a placeholder");
                if (this.plugin.getKnockbackManager() == null) {
                    var1.sendMessage(ChatColor.GRAY + "(knockback disabled)");
                } else {
                    var1.sendMessage(ChatColor.GOLD + "Knockback:");
                    var1.sendMessage(ChatColor.YELLOW + "/sprac onlycombo - only combo mode ");
                    var1.sendMessage(ChatColor.YELLOW + "/sprac horizontal/vertical <value>");
                    var1.sendMessage(ChatColor.YELLOW + "/sprac airhorizontal/vertical <value>");
                    var1.sendMessage(ChatColor.YELLOW + "/sprac combohorizontal/vertical <value>");
                    var1.sendMessage(
                            ChatColor.YELLOW + "/sprac comboairhorizontal/vertical <value>");
                }
                return true;
            }
        } else {
            StringBuilder var23 = new StringBuilder();
            for (int var52 = 1; var52 < var4.length; var52++) {
                var23.append(var4[var52]);
            }
            var1.sendMessage(
                    this.plugin
                            .getPlaceholders()
                            .replacePlaceholders(
                                    var1 instanceof Player ? (Player) var1 : null,
                                    var23.toString(),
                                    "",
                                    true));
            return true;
        }
    }

    public void teleportToWorld(Player var1, String var2) {
        Player var3 = Bukkit.getPlayer(var2);
        if (var3 != null) {
            this.sendPlayerStats(var1, var3);
        } else {
            Scheduler.runAsync(
                    () -> {
                        OfflinePlayer var3x = Bukkit.getOfflinePlayer(var2);
                        Scheduler.runSync(
                                () -> {
                                    if (var1 != null) {
                                        if (var3x.hasPlayedBefore()) {
                                            this.sendPlayerStats(var1, var3x);
                                        } else {
                                            var1.sendMessage(
                                                    ChatColor.RED
                                                            + "That player has not played on this server!");
                                        }
                                    }
                                });
                    });
        }
    }

    private void sendPlayerStats(Player var1, OfflinePlayer var2) {
        String var3 = var2.getName();
        UUID var4 = var2.getUniqueId();
        Inventory var5 =
                Bukkit.createInventory(
                        new StrikePracticeCommand.InventoryHolderImpl(var4),
                        27,
                        ChatColor.RED + "SP Info: " + var3);
        PlayerDataFile var6 = new PlayerDataFile(this.plugin, var4, false);
        YamlConfiguration var7 = var6.getConfig();
        var5.setItem(
                4,
                ItemStackUtil.createItem(
                        Material.SKULL_ITEM,
                        ChatColor.BLUE + "Name: " + var3,
                        (byte) 3,
                        ChatColor.GRAY + "UUID: " + var4.toString()));
        var5.setItem(
                1,
                ItemStackUtil.createItem(
                        Material.BOOK_AND_QUILL,
                        var7 == null
                                ? ChatColor.RED + "Data file exists: false"
                                : ChatColor.YELLOW + "Data file exists: true"));
        SimpleDateFormat var8 = new SimpleDateFormat("yyyy/MM/dd HH:mm");
        var5.setItem(
                7,
                ItemStackUtil.createItem(
                        Material.COMPASS,
                        ChatColor.BLUE + "Played",
                        (byte) 0,
                        Arrays.asList(
                                ChatColor.GRAY
                                        + "First played: "
                                        + var8.format(var2.getFirstPlayed()),
                                ChatColor.GRAY
                                        + "Last played: "
                                        + var8.format(var2.getLastPlayed()))));
        if (var7 != null) {
            BattleKit var9 =
                    this.plugin.getPlayerKitsHandler().loadPlayerKits(var4, var6).getCustomKit();
            var5.setItem(
                    10,
                    ItemStackUtil.createItem(
                            var9.getIcon().getType(),
                            var9.getName(),
                            (byte) 0,
                            Arrays.asList(
                                    ChatColor.RED + "Click to preview the player's custom kit.",
                                    ChatColor.RED
                                            + "Middle click to delete the player's custom kit.")));
            if (!var2.isOnline()) {
                var5.setItem(
                        16,
                        ItemStackUtil.createItem(
                                Material.PAPER,
                                ChatColor.BLUE
                                        + "Language: "
                                        + (var7.get("language") == null
                                                ? LanguageManager.getDefaultLanguage(null)
                                                : var7.getString("language"))));
            }
        }
        if (var2.isOnline()) {
            Player var14 = (Player) var2;
            var5.setItem(
                    16,
                    ItemStackUtil.createItem(
                            Material.PAPER,
                            ChatColor.BLUE
                                    + "Language: "
                                    + PlayerSettings.getPlayerSettings(var14.getUniqueId())
                                            .getLanguage()));
            Fight var10 = AbstractFight.getCurrentFight(var14);
            if (var10 != null) {
                var5.setItem(
                        19,
                        ItemStackUtil.createItem(
                                Material.DIAMOND_SWORD,
                                ChatColor.BLUE + "In Fight: true",
                                (byte) 0,
                                ChatColor.RED
                                        + "Click to teleport to the fight arena (Arena: "
                                        + (var10.getArena() == null
                                                ? "unknown arena"
                                                : var10.getArena().getName())
                                        + ")"));
            } else {
                var5.setItem(
                        19,
                        ItemStackUtil.createItem(
                                Material.DIAMOND_SWORD, ChatColor.BLUE + "In Fight: false"));
            }
            var5.setItem(
                    22,
                    ItemStackUtil.createItem(
                            Material.FEATHER,
                            ChatColor.BLUE + "Gamemode and flying",
                            (byte) 0,
                            Arrays.asList(
                                    ChatColor.GRAY + "Gamemode: " + var14.getGameMode(),
                                    ChatColor.GRAY + "Flying: " + var14.isFlying(),
                                    ChatColor.GRAY + "Allow Flight: " + var14.getAllowFlight())));
            Fight var11 = AbstractFight.getCurrentFight(var14);
            String var12 = "n/a";
            if (var11 instanceof Duel) {
                Duel var13 = (Duel) var11;
                if (var13.getP1().equals(var14.getName())) {
                    var12 = var13.getP2();
                } else if (var13.getP2().equals(var14.getName())) {
                    var12 = var13.getP1();
                }
            }
            var5.setItem(
                    13,
                    ItemStackUtil.createItem(
                            Material.ENCHANTED_BOOK,
                            ChatColor.BLUE + "StrikePractice Info:",
                            (byte) 0,
                            Arrays.asList(
                                    ChatColor.GRAY
                                            + "Spectator: "
                                            + this.plugin.getSpectatorHandler().isSpectator(var14),
                                    ChatColor.GRAY
                                            + "Max no damage ticks: "
                                            + var14.getMaximumNoDamageTicks()
                                            + " - No damage ticks: "
                                            + var14.getNoDamageTicks()
                                            + " - Kit: "
                                            + (BattleKit.getCurrentKit(var14) == null
                                                    ? "n/a"
                                                    : BattleKit.getCurrentKit(var14).getName()),
                                    ChatColor.GRAY + "In event: " + PvPEvent.getEventString(var14),
                                    ChatColor.GRAY + "1v1 Opponent: " + var12)));
            Party var15 = Party.getParty(var14);
            if (var15 != null) {
                var5.setItem(
                        25,
                        ItemStackUtil.createItem(
                                Material.EYE_OF_ENDER,
                                ChatColor.BLUE + "In Party: true",
                                (byte) 0,
                                Arrays.asList(
                                        ChatColor.YELLOW + "Owner: " + var15.getOwner(),
                                        ChatColor.GRAY
                                                + "Members: "
                                                + var15.getMembersNames().size(),
                                        ChatColor.GRAY + "In Fight: " + var15.isInFight(),
                                        ChatColor.RED + "Click to disband")));
            } else {
                var5.setItem(
                        25,
                        ItemStackUtil.createItem(
                                Material.EYE_OF_ENDER, ChatColor.BLUE + "In Party: false"));
            }
        }
        var1.openInventory(var5);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getCurrentItem() != null
                && var1.getWhoClicked() instanceof Player
                && var1.getInventory() != null
                && var1.getClickedInventory() != null
                && PermissionsManager.hasPermission(var1.getWhoClicked(), Permission.ADMIN)) {
            Player var2 = (Player) var1.getWhoClicked();
            ItemStack var3 = var1.getCurrentItem();
            if (var1.getClickedInventory().getHolder() != null
                    && var1.getClickedInventory().getHolder()
                            instanceof StrikePracticeCommand.InventoryHolderImpl
                    && var1.getView().getTitle() != null
                    && var1.getView().getTitle().startsWith(ChatColor.RED + "SP Info: ")) {
                var1.setCancelled(true);
                UUID var11 =
                        ((StrikePracticeCommand.InventoryHolderImpl)
                                        var1.getClickedInventory().getHolder())
                                .getUUID();
                if (var3 == null
                        || var3.getItemMeta() == null
                        || var3.getItemMeta().getLore() == null) {
                    return;
                }
                if (var1.getSlot() == 25 && !var3.getItemMeta().getLore().isEmpty()) {
                    String var16 = Bukkit.getServer().getOfflinePlayer(var11).getName();
                    Inventory var21 = Bukkit.createInventory(null, 27, "Disband party: " + var16);
                    var21.setItem(
                            11,
                            ItemStackUtil.createItem(
                                    Material.WOOL,
                                    ChatColor.DARK_RED + "Disband " + var16 + " 's party.",
                                    (byte) 14));
                    var21.setItem(
                            15,
                            ItemStackUtil.createItem(
                                    Material.WOOL, ChatColor.DARK_RED + "Cancel", (byte) 5));
                    var2.closeInventory();
                    var2.openInventory(var21);
                } else if (var1.getSlot() == 19) {
                    Player var13 = Bukkit.getPlayer(var11);
                    if (var13 == null) {
                        var2.closeInventory();
                        var2.sendMessage(ChatColor.RED + "The player is no longer online!");
                        return;
                    }
                    Fight var18 = AbstractFight.getCurrentFight(var13);
                    if (var18 == null) {
                        this.plugin.sendMessage(var2, "player-left-fight");
                        return;
                    }
                    if (var18.getArena() != null
                            && var18.getArena().getCenter() != null
                            && Bukkit.getWorld(var18.getArena().getCenter().getWorld().getName())
                                    != null) {
                        var2.closeInventory();
                        var2.sendMessage(ChatColor.GRAY + "Teleporting...");
                        Teleporter.teleport(var2, var18.getArena().getCenter());
                    } else {
                        var2.sendMessage(ChatColor.RED + "Invalid arena!");
                    }
                } else if (var1.getSlot() == 10) {
                    if (var1.getClick().equals(ClickType.MIDDLE)) {
                        String var14 = Bukkit.getServer().getOfflinePlayer(var11).getName();
                        Inventory var19 = Bukkit.createInventory(null, 27, "Delete kit: " + var14);
                        var19.setItem(
                                11,
                                ItemStackUtil.createItem(
                                        Material.WOOL,
                                        ChatColor.DARK_RED + "Delete " + var14 + " 's custom kit.",
                                        (byte) 14));
                        var19.setItem(
                                15,
                                ItemStackUtil.createItem(
                                        Material.WOOL, ChatColor.DARK_RED + "Cancel", (byte) 5));
                        var2.closeInventory();
                        var2.openInventory(var19);
                    } else {
                        Player var15 = Bukkit.getPlayer(var11);
                        if (var15 != null) {
                            KitPreview.openPreview(
                                    var2,
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var15)
                                            .getCustomKit(),
                                    this.plugin);
                        } else {
                            PlayerDataFile var20 = new PlayerDataFile(this.plugin, var11, false);
                            YamlConfiguration var23 = var20.getConfig();
                            if (var23 != null) {
                                BattleKit var24 =
                                        this.plugin
                                                .getPlayerKitsHandler()
                                                .loadPlayerKits(var11, var20)
                                                .getCustomKit();
                                KitPreview.openPreview(var2, var24, this.plugin);
                            }
                        }
                    }
                }
            } else if (var1.getView().getTitle().startsWith("Disband party: ")) {
                if (var3.getDurability() == 5) {
                    var2.closeInventory();
                } else if (var3.getDurability() == 14) {
                    String var4 = var1.getView().getTitle().replace("Disband party: ", "");
                    Player var5 = Bukkit.getPlayer(var4);
                    if (var5 == null) {
                        var2.sendMessage(ChatColor.RED + "Player not found!");
                    } else {
                        Party var6 = Party.getParty(var5);
                        if (var6 == null) {
                            var2.sendMessage(
                                    ChatColor.RED + "That player doesn't have a party anymore.");
                        } else {
                            for (String var8 : var6.getMembersNames()) {
                                Player var9 = Bukkit.getPlayer(var8);
                                this.plugin.sendMessage(var9, "party-was-deleted");
                            }
                            var6.disbandParty();
                            var2.sendMessage(ChatColor.BLUE + "The party was disbanded!");
                        }
                    }
                    var2.closeInventory();
                }
            } else if (var1.getView().getTitle().startsWith("Delete kit: ")) {
                UUID var10 =
                        Bukkit.getOfflinePlayer(
                                        var1.getView().getTitle().replace("Delete kit: ", ""))
                                .getUniqueId();
                if (var3.getDurability() == 5) {
                    var2.closeInventory();
                } else if (var3.getDurability() == 14) {
                    PlayerDataFile var12 = new PlayerDataFile(this.plugin, var10, false);
                    YamlConfiguration var17 = var12.getConfig();
                    if (var17 != null) {
                        Player var22 = Bukkit.getPlayer(var10);
                        if (var22 != null) {
                            this.plugin
                                    .getPlayerKitsHandler()
                                    .setCustomKitMeta(
                                            var22,
                                            this.plugin.getPlayerKitsHandler().getDefaultKit());
                        }
                        var17.set("kit", this.plugin.getPlayerKitsHandler().getDefaultKit());
                        Bukkit.getLogger()
                                .info(
                                        var2.getName()
                                                + " has reset the custom kit of the uuid "
                                                + var10);
                        var2.sendMessage(ChatColor.RED + "You have reset the player's custom kit!");
                        var2.closeInventory();
                    }
                }
            }
        }
    }

    static class InventoryHolderImpl implements InventoryHolder {

        private final UUID uuid;

        public InventoryHolderImpl(UUID var1) {
            this.uuid = var1;
        }

        public UUID getUUID() {
            return this.uuid;
        }

        public Inventory getInventory() {
            return null;
        }
    }
}
