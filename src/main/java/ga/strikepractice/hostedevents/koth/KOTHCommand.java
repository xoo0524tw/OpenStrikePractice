package ga.strikepractice.hostedevents.koth;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@CommandCompleter(firstArgument = {"join", "leave", "spawn1", "spawn2", "corner1", "corner2"})
public class KOTHCommand implements CommandExecutor {

    public static KOTH koth;

    private final StrikePractice plugin;

    public static boolean open;

    public static List<UUID> joined = new ArrayList<>();

    public KOTHCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length > 1
                && var4[0].equalsIgnoreCase("start")
                && PermissionsManager.hasPermission(var1, Permission.KOTH_HOST)) {
            tryToStart(var1, new String[] {var4[1]}, this.plugin);
            return true;
        }
        if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.KOTH_HOST)
                && var4[0].equalsIgnoreCase("stop")) {
            if (koth != null) {
                koth.stop();
                joined.clear();
                var1.sendMessage(ChatColor.RED + "Stopped!");
            }
            open = false;
            return true;
        } else if (var4.length > 0
                && var4[0].equalsIgnoreCase("open")
                && PermissionsManager.hasPermission(var1, Permission.KOTH_HOST)) {
            if (getFirstSpawn(this.plugin) == null) {
                var1.sendMessage(ChatColor.RED + "The spawn1 location is invalid!");
            }
            if (getSecondSpawn(this.plugin) == null) {
                var1.sendMessage(ChatColor.RED + "The spawn2 location is invalid!");
            }
            if (getLobbyLocation(this.plugin) == null) {
                var1.sendMessage(ChatColor.RED + "The corner1 location is invalid!");
            }
            if (getSecondCorner(this.plugin) == null) {
                var1.sendMessage(ChatColor.RED + "The corner2 location is invalid!");
            } else if (!open) {
                var1.sendMessage(ChatColor.BLUE + "The event is now open!");
                open = true;
            } else {
                var1.sendMessage(ChatColor.RED + "The event is already open!");
            }
            return true;
        } else {
            if (var1 instanceof Player) {
                Player var5 = (Player) var1;
                if ((AbstractFight.isInFight(var5)
                                || var5.hasMetadata("StrikePracticeWaitingQueue")
                                || PvPEvent.isInEvent(var5))
                        && var4.length > 0
                        && !var4[0].equalsIgnoreCase("leave")) {
                    this.plugin.sendMessage(var5, "can-not-do-while-in-match");
                    return true;
                }
                if (var4.length > 0 && var4[0].equalsIgnoreCase("leave")) {
                    if (koth == null
                            || !koth.getTeam1().getMembers().contains(var5.getUniqueId())
                                    && !koth.getTeam2().getMembers().contains(var5.getUniqueId())) {
                        for (UUID var12 : joined) {
                            Player var14 = Bukkit.getPlayer(var12);
                            if (var14 != null) {
                                this.plugin.sendMessage(
                                        var14,
                                        "koth-left",
                                        MapUtil.mapOf("<player>", var5.getName()));
                            }
                        }
                    } else {
                        koth.getTeam1().getMembers().remove(var5.getUniqueId());
                        koth.getTeam2().getMembers().remove(var5.getUniqueId());
                        this.plugin.clear(var5, true, true);
                        for (UUID var11 : joined) {
                            Player var13 = Bukkit.getPlayer(var11);
                            if (var13 != null) {
                                this.plugin.sendMessage(
                                        var13,
                                        "koth-left",
                                        MapUtil.mapOf("<player>", var5.getName()));
                            }
                        }
                        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                            this.plugin.getTagManager().removeFromTeams(var5);
                        }
                    }
                    if (!joined.contains(var5.getUniqueId())) {
                        this.plugin.sendMessage(
                                var5, "koth-left", MapUtil.mapOf("<player>", var5.getName()));
                    }
                    joined.remove(var5.getUniqueId());
                    return true;
                }
                if (Party.getParty(var5) != null) {
                    this.plugin.sendMessage(var5, "can-not-do-while-in-party");
                    return true;
                }
                if (var4.length > 0 && var4[0].equalsIgnoreCase("join")) {
                    if (AbstractFight.isInFight(var5) || PvPEvent.isInEvent(var5)) {
                        this.plugin.sendMessage(var5, "can-not-do-while-in-match");
                        return true;
                    }
                    if (!open) {
                        this.plugin.sendMessage(var5, "koth-has-not-started");
                        return true;
                    }
                    if (koth != null && koth.hasStarted()) {
                        if (StrikePractice.getInstance()
                                .getConfiguration()
                                .getBoolean("koth.anytime-join")) {
                            if (koth != null) {
                                if (koth.hasStarted()) {
                                    koth.spawnPlayer(var5);
                                } else {
                                    this.plugin.sendMessage(var5, "koth-has-not-started");
                                }
                            }
                        } else {
                            this.plugin.sendMessage(var5, "koth-already-started");
                        }
                    } else if (!joined.contains(var5.getUniqueId())) {
                        QueueManager.leaveQueue(var5, true);
                        if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                            this.plugin.getSpectatorHandler().removeSpectator(var5, false);
                        }
                        joined.add(var5.getUniqueId());
                        for (UUID var7 : joined) {
                            Player var8 = Bukkit.getPlayer(var7);
                            if (var8 != null) {
                                this.plugin.sendMessage(
                                        var8,
                                        "koth-joined",
                                        MapUtil.mapOf("<player>", var5.getName()));
                            }
                        }
                    }
                } else if (var4.length > 0
                        && var4[0].equalsIgnoreCase("spawn1")
                        && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                    this.plugin
                            .getConfiguration()
                            .set("koth.spawn1", new SerializableLocation(var5.getLocation()));
                    this.plugin.saveConfig();
                    var5.sendMessage(ChatColor.RED + "You have set the spawn1.");
                } else if (var4.length > 0
                        && var4[0].equalsIgnoreCase("spawn2")
                        && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                    this.plugin
                            .getConfiguration()
                            .set("koth.spawn2", new SerializableLocation(var5.getLocation()));
                    this.plugin.saveConfig();
                    var5.sendMessage(ChatColor.RED + "You have set the spawn2.");
                } else if (var4.length > 0
                        && var4[0].equalsIgnoreCase("corner1")
                        && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                    this.plugin
                            .getConfiguration()
                            .set("koth.corner1", new SerializableLocation(var5.getLocation()));
                    this.plugin.saveConfig();
                    var5.sendMessage(ChatColor.RED + "You have set the corner1.");
                    var5.sendMessage(
                            ChatColor.GRAY
                                    + "Note: the corners mean the capping area, not the arena corners! Set one a block below and one a few blocks above the ground.");
                } else if (var4.length > 0
                        && var4[0].equalsIgnoreCase("corner2")
                        && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                    this.plugin
                            .getConfiguration()
                            .set("koth.corner2", new SerializableLocation(var5.getLocation()));
                    this.plugin.saveConfig();
                    var5.sendMessage(ChatColor.RED + "You have set the corner2.");
                    var5.sendMessage(
                            ChatColor.GRAY
                                    + "Note: the corners mean the capping area, not the arena corners! Set one a block below and one a few blocks above the ground.");
                } else {
                    if (PermissionsManager.hasPermission(var5, Permission.KOTH_HOST)) {
                        var5.sendMessage(ChatColor.GOLD + "/koth open");
                        var5.sendMessage(ChatColor.GOLD + "/koth start <kit>");
                        var5.sendMessage(ChatColor.GOLD + "/koth spawn1");
                        var5.sendMessage(ChatColor.GOLD + "/koth spawn2");
                        var5.sendMessage(ChatColor.GOLD + "/koth corner1");
                        var5.sendMessage(ChatColor.GOLD + "/koth corner2");
                        var5.sendMessage(ChatColor.GOLD + "/koth stop");
                    }
                    var5.sendMessage(ChatColor.YELLOW + "/koth join");
                    var5.sendMessage(ChatColor.YELLOW + "/koth leave");
                }
            }
            return false;
        }
    }

    public static boolean tryToStart(CommandSender var0, String[] var1, StrikePractice var2) {
        if (koth != null && koth.hasStarted()) {
            var0.sendMessage("KOTH event has already started!");
            return false;
        }
        BattleKit var3 = BattleKit.getKit(var1[0]);
        if (var3 == null) {
            var0.sendMessage(ChatColor.RED + "Invanlid kit!");
            return false;
        }
        Location var4 = null;
        Location var5 = null;
        Location var6 = null;
        Location var7 = null;
        try {
            var4 = getFirstSpawn(var2);
            var5 = getSecondSpawn(var2);
            var6 = getLobbyLocation(var2);
            var7 = getSecondCorner(var2);
        } catch (Exception var9) {
            var0.sendMessage(
                    ChatColor.RED
                            + "Invalid locations! Be sure that spawn, corner1 and corner2 are set before starting the event.");
            return false;
        }
        koth = new KOTH(var3, var4, var5, var6, var7, getTimer(var2), var2);
        koth.start();
        var0.sendMessage(ChatColor.YELLOW + "Starting KoTH...");
        return true;
    }

    private static int getTimer(StrikePractice var0) {
        return var0.getConfiguration().getInt("koth.timer");
    }

    private static Location getFirstSpawn(StrikePractice var0) {
        return getLocation(var0, "koth.spawn1");
    }

    private static Location getSecondSpawn(StrikePractice var0) {
        return getLocation(var0, "koth.spawn2");
    }

    private static Location getLobbyLocation(StrikePractice var0) {
        return getLocation(var0, "koth.corner1");
    }

    private static Location getSecondCorner(StrikePractice var0) {
        return getLocation(var0, "koth.corner2");
    }

    private static Location getLocation(StrikePractice var0, String var1) {
        Object var2 = var0.getConfiguration().get(var1);
        return var2 != null && var2 instanceof SerializableLocation
                ? ((SerializableLocation) var2).toLocation()
                : null;
    }
}
