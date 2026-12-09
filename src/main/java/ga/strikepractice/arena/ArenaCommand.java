package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.BlockDataUtil;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.StringUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ArenaCommand implements CommandExecutor, TabCompleter {

    private final StrikePractice plugin;

    private final Map<UUID, Long> lastTeleportTimestamps = new HashMap<>();

    public static String[] SPECIAL_ARENA_KEYWORDS =
            new String[] {"sumo", "skywars", "spleef", "parkour"};

    public ArenaCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            final Player var5 = (Player) var1;
            if (var4.length == 0) {
                var5.sendMessage(ChatColor.GOLD + "/arena create <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena delete <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena pos1 <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena pos2 <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena center <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena corner1 <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena corner2 <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena build <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena kits <arena> <kit>");
                var5.sendMessage(ChatColor.GOLD + "/arena ffa <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena clearkits <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena removekit <arena> <kit>");
                var5.sendMessage(ChatColor.GOLD + "/arena teleport <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena info <arena>");
                var5.sendMessage(ChatColor.GOLD + "/arena list [filter text]");
                var5.sendMessage(ChatColor.GOLD + "/arena list all (shows copies too)");
                var5.sendMessage(ChatColor.GOLD + "/arena toggle <arena> [true/false]");
                var5.sendMessage(ChatColor.GOLD + "/arena alerts");
                var5.sendMessage(ChatColor.GOLD + "/arena displayname <name> <displayname>");
                var5.sendMessage(ChatColor.GOLD + "/arena copypaste <name>");
                var5.sendMessage(
                        ChatColor.RED
                                + "NEW: /arena icon <name>"
                                + ChatColor.GRAY
                                + " (hold the icon in your hand)");
                return true;
            }
            if (!var4[0].equalsIgnoreCase("all") && !var4[0].equalsIgnoreCase("list")) {
                if (var4[0].toLowerCase().contains("alerts")) {
                    if (var5.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                        var5.removeMetadata("StrikePracticeRollbackRateAlerts", this.plugin);
                        var5.sendMessage(ChatColor.RED + "Rollback alerts turned off.");
                        DefaultArena.rollbackAlerts = false;
                    } else {
                        var5.setMetadata(
                                "StrikePracticeRollbackRateAlerts",
                                new FixedMetadataValue(this.plugin, true));
                        var5.sendMessage(ChatColor.RED + "Rollback alerts turned on.");
                        DefaultArena.rollbackAlerts = true;
                    }
                }
            } else {
                if (this.plugin.getArenasManager().getArenas().isEmpty()) {
                    var5.sendMessage(ChatColor.RED + "No arenas found!");
                    return true;
                }
                String var6 = var4.length > 1 ? var4[1].toLowerCase() : null;
                var1.sendMessage(
                        ChatColor.GOLD
                                + "Arena List - Total Arenas: "
                                + this.plugin.getArenasManager().getArenas().size());
                for (Arena var8 : this.plugin.getArenasManager().getArenas()) {
                    if (var6 == null && !var8.getName().contains(":")
                            || var6 != null
                                    && (var6.equals("all") || var8.getName().contains(var6))) {
                        var1.sendMessage(
                                ChatColor.YELLOW
                                        + "- "
                                        + var8.getName()
                                        + " (Displayname: "
                                        + ChatColor.RESET
                                        + var8.getDisplayName()
                                        + ChatColor.YELLOW
                                        + ")");
                    }
                }
            }
            if (var4.length > 1) {
                final Arena var18 = this.findArena(var4[1], var5);
                switch (var4[0].toLowerCase()) {
                    case "create":
                        if (var18 != null) {
                            var5.sendMessage(ChatColor.RED + "That arena already exists!");
                            return true;
                        }
                        if (!StringUtil.isAlphaNumeric(var4[1])) {
                            var5.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
                            return true;
                        }
                        if (!var5.getWorld()
                                .getName()
                                .equalsIgnoreCase(StrikePractice.stackArenasWorld)) {
                            var5.sendMessage(
                                    ChatColor.RED
                                            + ""
                                            + ChatColor.BOLD
                                            + "WARNING: You are creating an arena outside the arenas world '"
                                            + StrikePractice.stackArenasWorld
                                            + "'!");
                            var5.sendMessage(
                                    ChatColor.RED
                                            + ""
                                            + ChatColor.BOLD
                                            + "Use /sprac arenasworld to go there and create arenas there. Copies/stacking may not work correctly otherwise.");
                        }
                        String var9 = var4[1].toLowerCase();
                        DefaultArena var10 = new DefaultArena(var9);
                        var10.saveForStrikePractice();
                        var5.sendMessage(ChatColor.BLUE + "Created a new arena!");
                        this.sendSetupChecklist(var5, var10);
                        if (var9.contains("build")) {
                            var5.sendMessage(
                                    ChatColor.RED
                                            + "Arena name contains 'build'. Arena build enabled. You can change that with /arena build "
                                            + var9);
                            var10.setBuild(true);
                        }
                        if (!var9.equals("sumoevent")) {
                            for (String var25 : SPECIAL_ARENA_KEYWORDS) {
                                if (var9.contains(var25)) {
                                    for (BattleKit var28 : this.plugin.kits) {
                                        String var29 = var28.getName();
                                        if (var29 != null && var29.toLowerCase().contains(var25)) {
                                            ClickableMessage.sendMessage(
                                                    var5,
                                                    ChatColor.RED
                                                            + "Click here if you want to force '"
                                                            + var29
                                                            + "' kit to use this arena. Otherwise all kits (that aren't set to other arenas) can use this arena.",
                                                    "/arena kits " + var9 + " " + var29);
                                        }
                                    }
                                }
                            }
                        }
                        break;
                    case "delete":
                    case "remove":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            int var11 = this.removeStackedCopies(var18);
                            if (var18.removeFromStrikePractice()) {
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Deleted the arena "
                                                + var18.getName()
                                                + ".");
                            } else {
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Deleted the arena "
                                                + var18.getName()
                                                + " (was not found anyways).");
                            }
                            if (var11 > 0) {
                                var5.sendMessage(
                                        ChatColor.GRAY
                                                + "Also removed "
                                                + var11
                                                + " stacked copies of "
                                                + var18.getName()
                                                + ".");
                            }
                        }
                        break;
                    case "info":
                    case "show":
                        if (var18 == null) {
                            var5.sendMessage(ChatColor.RED + "That arena does not exist!");
                        } else {
                            var5.sendMessage(ChatColor.GOLD + "Arena Info: " + var18.getName());
                            var5.sendMessage(ChatColor.YELLOW + "Enabled: " + var18.isEnabled());
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Display name: "
                                            + ChatColor.RESET
                                            + var18.getDisplayName());
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Pos1: "
                                            + (var18.getLoc1() == null
                                                    ? null
                                                    : new SerializableLocation(var18.getLoc1())
                                                            .toReadableString()));
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Pos2: "
                                            + (var18.getLoc2() == null
                                                    ? null
                                                    : new SerializableLocation(var18.getLoc2())
                                                            .toReadableString()));
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Center: "
                                            + (var18.getCenter() == null
                                                    ? null
                                                    : new SerializableLocation(var18.getCenter())
                                                            .toReadableString()));
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Corner1: "
                                            + (var18.getCorner1() == null
                                                    ? null
                                                    : new SerializableLocation(var18.getCorner1())
                                                            .toReadableString()));
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Corner2: "
                                            + (var18.getCorner2() == null
                                                    ? null
                                                    : new SerializableLocation(var18.getCorner2())
                                                            .toReadableString()));
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Kits: "
                                            + var18.getKits()
                                                    .toString()
                                                    .replace("[", "")
                                                    .replace("]", ""));
                            var5.sendMessage(ChatColor.YELLOW + "Build: " + var18.isBuild());
                            var5.sendMessage(ChatColor.YELLOW + "FFA: " + var18.isFFA());
                            var5.sendMessage(ChatColor.YELLOW + "Copy: " + var18.isCopy());
                            if (var18.isCopy() && var18.getParent() != null) {
                                var5.sendMessage(
                                        ChatColor.YELLOW
                                                + "Parent: "
                                                + var18.getParent().getName());
                            }
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Available: "
                                            + !var18.isUsing()
                                            + (var18.isUsing()
                                                            && var18.isBuild()
                                                            && !this.plugin
                                                                    .getConfiguration()
                                                                    .getBoolean(
                                                                            "build-fights-in-main-arenas-world")
                                                            && var18.getCenter()
                                                                    .getWorld()
                                                                    .getName()
                                                                    .equals(
                                                                            StrikePractice
                                                                                    .stackArenasWorld)
                                                    ? " (config.yml has build-fights-in-main-arenas-world: false)"
                                                    : ""));
                            var5.sendMessage(
                                    ChatColor.YELLOW + "Needs rollback: " + var18.needsRollback());
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "Rollback rate: "
                                            + (var18.getCustomMaxChangesPerTick() <= 0
                                                    ? DefaultArena.maxBlockChangesPerTick
                                                    : var18.getCustomMaxChangesPerTick())
                                            + " blocks/tick");
                        }
                        break;
                    case "loc1":
                    case "pos1":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)
                                && this.validateArenaLocation(var5)) {
                            var18.setLoc1(var5.getLocation());
                            this.applyToCopies(
                                    var18,
                                    var2x ->
                                            var2x.setLoc1(
                                                    this.withWorld(
                                                            var5.getLocation(),
                                                            var2x.getCenter() != null
                                                                    ? var2x.getCenter().getWorld()
                                                                    : (var2x.getLoc1() != null
                                                                            ? var2x.getLoc1()
                                                                                    .getWorld()
                                                                            : null))));
                            var5.sendMessage(
                                    ChatColor.BLUE
                                            + "You have set the pos1 of the arena "
                                            + var18.getName()
                                            + ".");
                            var18.sendPossibleWrongWorldInfo(var5);
                            this.sendSetupChecklist(var5, var18);
                        }
                        break;
                    case "displayname":
                    case "name":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (var4.length > 2) {
                                var18.setDisplayName(CommonUtil.translateColors(var4[2]));
                                this.applyToCopies(
                                        var18,
                                        var1x -> var1x.setDisplayName(var18.getDisplayName()));
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "You have set a new displayname: "
                                                + ChatColor.RESET
                                                + var18.getDisplayName());
                            } else {
                                var5.sendMessage(
                                        ChatColor.YELLOW
                                                + "/arena displayname <arena> <displayname>");
                            }
                        }
                        break;
                    case "toggle":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            boolean var12 =
                                    var4.length > 2
                                            ? Boolean.parseBoolean(var4[2])
                                            : !var18.isEnabled();
                            var18.setEnabled(var12);
                            this.applyToCopies(var18, var1x -> var1x.setEnabled(var12));
                            var5.sendMessage(
                                    ChatColor.BLUE
                                            + "Arena "
                                            + var18.getName()
                                            + " is now "
                                            + (var12
                                                    ? ChatColor.GREEN + "enabled"
                                                    : ChatColor.RED + "disabled")
                                            + ChatColor.BLUE
                                            + ".");
                        }
                        break;
                    case "loc2":
                    case "pos2":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (this.plugin
                                            .getConfiguration()
                                            .getBoolean("no-arenas-in-default-world")
                                    && !var5.getWorld()
                                            .getName()
                                            .equals(StrikePractice.stackArenasWorld)) {
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Arena creation is only available in the '"
                                                + StrikePractice.stackArenasWorld
                                                + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
                            } else if (this.validateArenaLocation(var5)) {
                                var18.setLoc2(var5.getLocation());
                                this.applyToCopies(
                                        var18,
                                        var2x ->
                                                var2x.setLoc2(
                                                        this.withWorld(
                                                                var5.getLocation(),
                                                                var2x.getCenter() != null
                                                                        ? var2x.getCenter()
                                                                                .getWorld()
                                                                        : (var2x.getLoc2() != null
                                                                                ? var2x.getLoc2()
                                                                                        .getWorld()
                                                                                : null))));
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "You have set the pos2 of the arena "
                                                + var4[1]
                                                + ".");
                                var18.sendPossibleWrongWorldInfo(var5);
                                this.sendSetupChecklist(var5, var18);
                            }
                        }
                        break;
                    case "copypaste":
                        if (this.validateArenaExists(var18, var4[1], var1)) {
                            if (var18.getCorner1() == null) {
                                var5.sendMessage(
                                        ChatColor.RED + "The corner1 of the arena is missing!");
                            } else if (var18.getCorner2() == null) {
                                var5.sendMessage(
                                        ChatColor.RED + "The corner2 of the arena is missing!");
                            } else if (var18.getCenter() == null) {
                                var5.sendMessage(
                                        ChatColor.RED + "The center of the arena is missing!");
                            } else if (!var18.getCenter()
                                    .getWorld()
                                    .getName()
                                    .equals(var5.getWorld().getName())) {
                                var5.sendMessage(ChatColor.RED + "You're not in the same world!");
                            } else {
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Copy pasting in 3 seconds. "
                                                + ChatColor.BOLD
                                                + "Move to cancel!");
                                final Location var23 = var5.getLocation();
                                (new BukkitRunnable() {

                                            public void run() {
                                                if (var5.getLocation().distanceSquared(var23)
                                                        > 0.5) {
                                                    var5.sendMessage(
                                                            ChatColor.RED
                                                                    + "Cancelled because you moved!");
                                                } else {
                                                    Location var1x = var18.getCorner1();
                                                    Location var2x = var18.getCorner2();
                                                    int var3x =
                                                            Math.max(
                                                                    var1x.getBlockX(),
                                                                    var2x.getBlockX());
                                                    int var4x =
                                                            Math.min(
                                                                    var1x.getBlockX(),
                                                                    var2x.getBlockX());
                                                    int var5x =
                                                            Math.max(
                                                                    var1x.getBlockY(),
                                                                    var2x.getBlockY());
                                                    int var6 =
                                                            Math.min(
                                                                    var1x.getBlockY(),
                                                                    var2x.getBlockY());
                                                    int var7 =
                                                            Math.max(
                                                                    var1x.getBlockZ(),
                                                                    var2x.getBlockZ());
                                                    int var8 =
                                                            Math.min(
                                                                    var1x.getBlockZ(),
                                                                    var2x.getBlockZ());
                                                    World var9 = var1x.getWorld();
                                                    if (!var9.getName()
                                                            .equals(var5.getWorld().getName())) {
                                                        var5.sendMessage(
                                                                ChatColor.RED
                                                                        + "You're not in the same world!");
                                                    } else {
                                                        var5.sendMessage(
                                                                ChatColor.BLUE + "Copy pasting...");
                                                        for (int var12 = var4x;
                                                                var12 <= var3x;
                                                                var12++) {
                                                            for (int var13 = var6;
                                                                    var13 <= var5x;
                                                                    var13++) {
                                                                for (int var14 = var8;
                                                                        var14 <= var7;
                                                                        var14++) {
                                                                    Location var10 =
                                                                            new Location(
                                                                                    var9, var12,
                                                                                    var13, var14);
                                                                    Location var11 =
                                                                            var10.clone()
                                                                                    .subtract(
                                                                                            var18
                                                                                                    .getCenter())
                                                                                    .add(var23);
                                                                    if (var11.getBlockY() >= 0
                                                                            && var10.getBlock()
                                                                                    != null) {
                                                                        if (var10.getBlock()
                                                                                        .getType()
                                                                                != null) {
                                                                            var11.getBlock()
                                                                                    .setType(
                                                                                            var10.getBlock()
                                                                                                    .getType());
                                                                            var11.getBlock()
                                                                                    .setData(
                                                                                            var10.getBlock()
                                                                                                    .getData());
                                                                        }
                                                                        Object var15 =
                                                                                BlockDataUtil
                                                                                        .getBlockData(
                                                                                                var10
                                                                                                        .getBlock());
                                                                        if (var15 != null) {
                                                                            BlockDataUtil
                                                                                    .setBlockData(
                                                                                            var11
                                                                                                    .getBlock(),
                                                                                            var15);
                                                                        }
                                                                        try {
                                                                            var11.getBlock()
                                                                                    .setBiome(
                                                                                            var10.getBlock()
                                                                                                    .getBiome());
                                                                        } catch (Exception var17) {
                                                                            if (SPDebugger
                                                                                    .getDEBUG()) {
                                                                                SPDebugger.debug(
                                                                                        "Failed to set biome "
                                                                                                + var10.getBlock()
                                                                                                        .getBiome()
                                                                                                + " at "
                                                                                                + var11);
                                                                            }
                                                                            if (SPDebugger
                                                                                    .getTRACE()) {
                                                                                var17
                                                                                        .printStackTrace();
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        var5.sendMessage(
                                                                ChatColor.BLUE + "Region pasted!");
                                                        String var18x = null;
                                                        for (int var19 = 0; var19 < 1000; var19++) {
                                                            var18x = var18.getName() + var19;
                                                            if (ArenaCommand.this
                                                                            .plugin
                                                                            .getArenasManager()
                                                                            .getArena(var18x)
                                                                    == null) {
                                                                break;
                                                            }
                                                        }
                                                        DefaultArena var20 =
                                                                new DefaultArena(var18x);
                                                        var20.saveForStrikePractice();
                                                        var5.sendMessage(
                                                                ChatColor.BLUE
                                                                        + "Created a new arena '"
                                                                        + var18x
                                                                        + "'");
                                                        var20.setBuild(var18.isBuild());
                                                        var23.setDirection(
                                                                var18.getCenter().getDirection());
                                                        var20.setCenter(var23);
                                                        Location var21 =
                                                                new Location(
                                                                        var18.getCenter()
                                                                                .getWorld(),
                                                                        var18.getCenter()
                                                                                .getBlockX(),
                                                                        var18.getCenter()
                                                                                .getBlockY(),
                                                                        var18.getCenter()
                                                                                .getBlockZ());
                                                        Location var22 =
                                                                new Location(
                                                                        var23.getWorld(),
                                                                        var23.getBlockX(),
                                                                        var23.getBlockY(),
                                                                        var23.getBlockZ());
                                                        var20.setLoc1(
                                                                var18.getLoc1()
                                                                        .clone()
                                                                        .subtract(var21)
                                                                        .add(var22));
                                                        var20.setLoc2(
                                                                var18.getLoc2()
                                                                        .clone()
                                                                        .subtract(var21)
                                                                        .add(var22));
                                                        var20.setCorner1(
                                                                var18.getCorner1()
                                                                        .clone()
                                                                        .subtract(var21)
                                                                        .add(var22));
                                                        var20.setCorner2(
                                                                var18.getCorner2()
                                                                        .clone()
                                                                        .subtract(var21)
                                                                        .add(var22));
                                                        if (!var18.getDisplayName()
                                                                .equals(var18.getName())) {
                                                            var20.setDisplayName(
                                                                    var18.getDisplayName());
                                                        }
                                                        var20.setKits(var18.getKits());
                                                        var5.sendMessage(
                                                                ChatColor.BLUE
                                                                        + "Positions, names, correct build mode and kits set.");
                                                        var5.sendMessage(
                                                                ChatColor.GOLD
                                                                        + "Everything done!");
                                                    }
                                                }
                                            }
                                        })
                                        .runTaskLater(this.plugin, 60L);
                            }
                        }
                        break;
                    case "corner1":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (this.plugin
                                            .getConfiguration()
                                            .getBoolean("no-arenas-in-default-world")
                                    && !var5.getWorld()
                                            .getName()
                                            .equals(StrikePractice.stackArenasWorld)) {
                                StrikePractice.getInstance();
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Arena creation is only available in the '"
                                                + StrikePractice.stackArenasWorld
                                                + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
                            } else {
                                var18.setCorner1(var5.getLocation());
                                this.applyToCopies(
                                        var18,
                                        var2x ->
                                                var2x.setCorner1(
                                                        this.withWorld(
                                                                var5.getLocation(),
                                                                var2x.getCenter() != null
                                                                        ? var2x.getCenter()
                                                                                .getWorld()
                                                                        : (var2x.getCorner1()
                                                                                        != null
                                                                                ? var2x.getCorner1()
                                                                                        .getWorld()
                                                                                : null))));
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "You have set the corner1 of the arena "
                                                + var18.getName()
                                                + ".");
                                var18.sendPossibleWrongWorldInfo(var5);
                                this.sendSetupChecklist(var5, var18);
                            }
                        }
                        break;
                    case "corner2":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (this.plugin
                                            .getConfiguration()
                                            .getBoolean("no-arenas-in-default-world")
                                    && !var5.getWorld()
                                            .getName()
                                            .equals(StrikePractice.stackArenasWorld)) {
                                StrikePractice.getInstance();
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Arena creation is only available in the '"
                                                + StrikePractice.stackArenasWorld
                                                + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
                            } else {
                                var18.setCorner2(var5.getLocation());
                                this.applyToCopies(
                                        var18,
                                        var2x ->
                                                var2x.setCorner2(
                                                        this.withWorld(
                                                                var5.getLocation(),
                                                                var2x.getCenter() != null
                                                                        ? var2x.getCenter()
                                                                                .getWorld()
                                                                        : (var2x.getCorner2()
                                                                                        != null
                                                                                ? var2x.getCorner2()
                                                                                        .getWorld()
                                                                                : null))));
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "You have set the corner2 of the arena "
                                                + var4[1]
                                                + ".");
                                var18.sendPossibleWrongWorldInfo(var5);
                                this.sendSetupChecklist(var5, var18);
                            }
                        }
                        break;
                    case "centre":
                    case "center":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)
                                && this.validateArenaLocation(var5)) {
                            var18.setCenter(var5.getLocation());
                            this.applyToCopies(
                                    var18,
                                    var2x ->
                                            var2x.setCenter(
                                                    this.withWorld(
                                                            var5.getLocation(),
                                                            var2x.getCenter() != null
                                                                    ? var2x.getCenter().getWorld()
                                                                    : (var2x.getLoc1() != null
                                                                            ? var2x.getLoc1()
                                                                                    .getWorld()
                                                                            : null))));
                            var5.sendMessage(
                                    ChatColor.BLUE
                                            + "You have set the center of the arena "
                                            + var18.getName()
                                            + ".");
                            var18.sendPossibleWrongWorldInfo(var5);
                            this.sendSetupChecklist(var5, var18);
                        }
                        break;
                    case "build":
                    case "togglebuild":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            var18.setBuild(!var18.isBuild());
                            boolean var13 = var18.isBuild();
                            this.applyToCopies(var18, var1x -> var1x.setBuild(var13));
                            if (var18.isBuild()) {
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "The arena "
                                                + var18.getName()
                                                + " is now a build arena.");
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Only kits that have 'build: true' can use this arena.");
                            } else {
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "The arena "
                                                + var18.getName()
                                                + " is no longer a build arena.");
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Only kits that have 'build: false' can use this arena.");
                            }
                        }
                        break;
                    case "ffa":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (!var18.isFFA()) {
                                if (var18.getCenter() == null
                                        || var18.getLoc1() == null
                                        || var18.getLoc2() == null
                                        || var18.getKits().isEmpty()) {
                                    var5.sendMessage(
                                            ChatColor.RED + "This arena is not valid for FFA!");
                                    var5.sendMessage(
                                            ChatColor.RED
                                                    + "Make sure the arena has a center, pos1, pos2 and at least 1 kit!");
                                    return true;
                                }
                                if (this.plugin.getFFAManager().useCopiedArenas
                                        && !var18.getCenter()
                                                .getWorld()
                                                .getName()
                                                .equals(StrikePractice.stackArenasWorld)) {
                                    var5.sendMessage(
                                            ChatColor.RED + "This arena is not valid for FFA!");
                                    var5.sendMessage(
                                            ChatColor.RED
                                                    + "Make sure the arena is in /sprac arenasworld");
                                    return true;
                                }
                            }
                            var18.setFFA(!var18.isFFA());
                            if (var18.isFFA()) {
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "The arena "
                                                + var18.getName()
                                                + " is now an ffa arena.");
                                var5.sendMessage(
                                        ChatColor.GREEN
                                                + "Join the arena with /"
                                                + var18.getName()
                                                + ". Remember to restart the server first!");
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Please note that this arena is no longer used for normal fights (queue, duel, party). Do the command again to cancel it.");
                            } else {
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "The arena "
                                                + var18.getName()
                                                + " is no longer an ffa arena.");
                            }
                            if (var18.isFFA() && var18.getKits().isEmpty()) {
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "Remember to add at least 1 kit with /arena kits <arena> <kit>!");
                            }
                            boolean var14 = var18.isFFA();
                            this.applyToCopies(var18, var1x -> var1x.setFFA(var14));
                        }
                        break;
                    case "kits":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (var4.length > 2) {
                                if (!StringUtil.isAlphaNumeric(var4[2])) {
                                    var5.sendMessage(
                                            ChatColor.RED + "The name must be alphanumeric!");
                                    return true;
                                }
                                var18.getKits().add(var4[2].toLowerCase());
                                this.applyToCopies(
                                        var18, var1x -> var1x.getKits().add(var4[2].toLowerCase()));
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "Current specified kits of the arena '"
                                                + var18.getName()
                                                + "': "
                                                + var18.getKits()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                                BattleKit var26 = BattleKit.getKit(var4[2].toLowerCase());
                                if (var26 == null) {
                                    var5.sendMessage(
                                            ChatColor.RED
                                                    + "Couldn't find that kit but it was still added.");
                                } else if (var26.isBuild() && !var18.isBuild()) {
                                    ClickableMessage.sendMessage(
                                            var5,
                                            ChatColor.RED
                                                    + "The kit is build but the arena is not build. Click here or do /arena build "
                                                    + var18.getName()
                                                    + " or /battlekit build "
                                                    + var26.getName(),
                                            "/arena build " + var18.getName());
                                } else if (!var26.isBuild() && var18.isBuild()) {
                                    ClickableMessage.sendMessage(
                                            var5,
                                            ChatColor.RED
                                                    + "The arena is build but the kit is not build. Click here or do /battlekit build "
                                                    + var18.getName()
                                                    + " or /arena build "
                                                    + var18.getName(),
                                            "/battlekit build " + var26.getName());
                                }
                            } else {
                                var5.sendMessage(
                                        ChatColor.BLUE + "/arena kits <name> <kit> - add a kit");
                                var5.sendMessage(
                                        ChatColor.BLUE
                                                + "Current specified kits of the arena '"
                                                + var18.getName()
                                                + "': "
                                                + var18.getKits()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                            }
                        }
                        break;
                    case "clearkits":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            var18.getKits().clear();
                            this.applyToCopies(var18, var0 -> var0.getKits().clear());
                            var5.sendMessage(
                                    ChatColor.BLUE
                                            + "The arena doesn't have specified kits anymore.");
                        }
                        break;
                    case "removekit":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (var4.length > 2) {
                                var18.getKits().remove(var4[2].toLowerCase());
                                this.applyToCopies(
                                        var18,
                                        var1x -> var1x.getKits().remove(var4[2].toLowerCase()));
                            }
                            var5.sendMessage(
                                    ChatColor.BLUE
                                            + "Current specified kits of the arena '"
                                            + var18.getName()
                                            + "': "
                                            + var18.getKits()
                                                    .toString()
                                                    .replace("[", "")
                                                    .replace("]", ""));
                        }
                        break;
                    case "teleport":
                    case "tp":
                        if (this.validateArenaExists(var18, var4[1], var1)) {
                            UUID var15 = var5.getUniqueId();
                            if (this.lastTeleportTimestamps.getOrDefault(var15, 0L) + 5000L
                                    > System.currentTimeMillis()) {
                                var5.sendMessage(
                                        ChatColor.GREEN
                                                + "Trying to find a specific arena? Use /sprac findarena to find nearby arenas.");
                            }
                            this.lastTeleportTimestamps.put(var15, System.currentTimeMillis());
                            Location var16 = var18.getCenter();
                            var5.sendMessage("Teleporting...");
                            if (var16 != null
                                    && var16.getWorld() != null
                                    && Bukkit.getWorld(var16.getWorld().getName()) != null) {
                                Teleporter.teleport(var5, var18.getCenter());
                            } else {
                                var5.sendMessage(ChatColor.RED + "Invalid location!");
                            }
                        }
                        break;
                    case "icon":
                    case "seticon":
                        if (this.validateArenaExists(var18, var4[1], var1)
                                && this.ensureNotStackedCopy(var18, var1)) {
                            if (!ItemStackUtil.isValid(var5.getItemInHand())) {
                                var5.sendMessage(ChatColor.RED + "Hold something in your hand.");
                                return true;
                            }
                            ItemStack var17 = var5.getItemInHand().clone();
                            if (!var17.getItemMeta().hasDisplayName()) {
                                var5.sendMessage(
                                        ChatColor.RED
                                                + "The item does not have a name. Using "
                                                + var18.getDisplayName()
                                                + ChatColor.RESET
                                                + ChatColor.GRAY
                                                + ". You can rename the icon with /sprac rename &6example_name");
                            }
                            var18.setIcon(var17);
                            this.applyToCopies(var18, var1x -> var1x.setIcon(var17));
                            var5.sendMessage(ChatColor.BLUE + "Icon set.");
                        }
                }
            }
        }
        return true;
    }

    private void sendSetupChecklist(Player var1, Arena var2) {
        String var3 = ChatColor.RED + "Do not forget to set";
        int var4 = 0;
        if (var2.getCenter() == null) {
            var3 = var3 + " center";
            var4++;
        }
        if (var2.getCorner1() == null) {
            var3 = var3 + (var4 > 0 ? " and corner1" : " corner1");
            var4++;
        }
        if (var2.getCorner2() == null) {
            var3 = var3 + (var4 > 0 ? " and corner2" : " corner2");
            var4++;
        }
        if (var2.getLoc1() == null) {
            var3 = var3 + (var4 > 0 ? (var2.getLoc2() != null ? " and pos1" : ", pos1") : " pos1");
            var4++;
        }
        if (var2.getLoc2() == null) {
            var3 = var3 + (var4 > 0 ? " and pos2" : " pos2");
            var4++;
        }
        if (var4 > 0) {
            var3 = var3 + "!";
            var1.sendMessage(var3);
        } else {
            var1.sendMessage(ChatColor.GREEN + "Arena successfully created!");
            this.plugin.getArenasManager().saveArenas();
        }
    }

    private boolean validateArenaExists(Arena var1, String var2, CommandSender var3) {
        if (var1 != null) {
            return true;
        }
        var3.sendMessage(ChatColor.RED + "That arena does not exist!");
        String var4 = var2.toLowerCase();
        int var5 = 0;
        for (Arena var7 : this.plugin.getArenasManager().getArenas()) {
            if (this.isSimilarName(var7.getName().toLowerCase(), var4)) {
                if (var5 == 0) {
                    var3.sendMessage(ChatColor.GOLD + "Arenas with similar name:");
                }
                if (++var5 < 10) {
                    var3.sendMessage(ChatColor.YELLOW + "- " + var7.getName());
                }
            }
        }
        return false;
    }

    private boolean isSimilarName(String var1, String var2) {
        return !var1.contains(var2) && !var2.contains(var1)
                ? StringUtil.similarity(var1, var2) > 0.8
                : true;
    }

    private Arena findArena(String var1, CommandSender var2) {
        for (Arena var4 : this.plugin.getArenasManager().getArenas()) {
            if (var4.getName().equalsIgnoreCase(var1)) {
                return var4;
            }
        }
        return null;
    }

    private boolean validateArenaLocation(Player var1) {
        if (this.plugin.getConfiguration().getBoolean("no-arenas-in-default-world")
                && !var1.getWorld().getName().equals(StrikePractice.stackArenasWorld)) {
            var1.sendMessage(
                    ChatColor.RED
                            + "Arena creation is only available in the '"
                            + StrikePractice.stackArenasWorld
                            + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
            return false;
        } else {
            int var2 = this.plugin.getConfiguration().getInt("insta-void-y-level", 0);
            if (var1.getLocation().getY() < var2) {
                var1.sendMessage(
                        ChatColor.RED
                                + "You cannot set the position below y="
                                + var2
                                + " (insta-void-y-level in config.yml)");
                return false;
            } else {
                return true;
            }
        }
    }

    public List<String> onTabComplete(
            CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length == 2) {
            List<String> var6 =
                    this.plugin.getArenasManager().getArenas().stream()
                            .map(Arena::getName)
                            .collect(Collectors.toList());
            var6.removeIf(var1x -> !var1x.toLowerCase().contains(var4[1].toLowerCase()));
            var6.sort(new ContainsComparator(var4[1]));
            return var6;
        } else if (var4.length == 1) {
            ArrayList<String> var5 =
                    new ArrayList<>(
                            Arrays.asList(
                                    "create",
                                    "delete",
                                    "pos1",
                                    "pos2",
                                    "center",
                                    "build",
                                    "corner1",
                                    "corner2",
                                    "kits",
                                    "ffa",
                                    "toggle",
                                    "removekit",
                                    "clearkits",
                                    "teleport",
                                    "info",
                                    "list",
                                    "copypaste",
                                    "displayname",
                                    "alerts",
                                    "seticon"));
            var5.sort(new ContainsComparator(var4[0]));
            var5.removeIf(var1x -> !var1x.toLowerCase().contains(var4[0].toLowerCase()));
            return var5;
        } else {
            return null;
        }
    }

    private boolean ensureNotStackedCopy(Arena var1, CommandSender var2) {
        if (var1 == null) {
            return false;
        } else if (this.isStackedCopy(var1)) {
            String var3 =
                    var1.getParent() != null ? var1.getParent().getName() : var1.getOriginalName();
            var2.sendMessage(
                    ChatColor.RED
                            + "This arena is a stacked copy and cannot be edited directly. Edit the parent arena '"
                            + var3
                            + "' instead; changes are mirrored to copies.");
            return false;
        } else {
            return true;
        }
    }

    private boolean isStackedCopy(Arena var1) {
        if (var1 == null) {
            return false;
        } else {
            return var1.isCopy() ? true : var1.getName().contains(":");
        }
    }

    private boolean isCopyOf(Arena var1, Arena var2) {
        return var1 != null
                && var2 != null
                && !var1.equals(var2)
                && !var1.getName().equals(var2.getName())
                && var1.getOriginalName().equalsIgnoreCase(var2.getName())
                && this.isStackedCopy(var1);
    }

    private void applyToCopies(Arena var1, Consumer<Arena> var2) {
        if (var1 != null && var2 != null) {
            for (Arena var4 : this.plugin.getArenasManager().getArenas()) {
                if (this.isCopyOf(var4, var1)) {
                    var2.accept(var4);
                }
            }
        }
    }

    private int removeStackedCopies(Arena var1) {
        int var2 = 0;
        Iterator var3 = this.plugin.getArenasManager().getArenas().iterator();
        while (var3.hasNext()) {
            Arena var4 = (Arena) var3.next();
            if (this.isCopyOf(var4, var1)) {
                var3.remove();
                var2++;
            }
        }
        return var2;
    }

    private Location withWorld(Location var1, World var2) {
        return var1 != null && var2 != null
                ? new Location(
                        var2, var1.getX(), var1.getY(), var1.getZ(), var1.getYaw(), var1.getPitch())
                : null;
    }
}
