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

    public KOTHCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 1 && args[0].equalsIgnoreCase("start")
                && PermissionsManager.hasPermission(sender, Permission.KOTH_HOST)) {
            tryToStart(sender, new String[] {args[1]}, this.plugin);
            return true;
        }
        if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.KOTH_HOST)
                && args[0].equalsIgnoreCase("stop")) {
            if (koth != null) {
                koth.stop();
                joined.clear();
                sender.sendMessage(ChatColor.RED + "Stopped!");
            }
            open = false;
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("open")
                && PermissionsManager.hasPermission(sender, Permission.KOTH_HOST)) {
            if (getFirstSpawn(this.plugin) == null) {
                sender.sendMessage(ChatColor.RED + "The spawn1 location is invalid!");
            }
            if (getSecondSpawn(this.plugin) == null) {
                sender.sendMessage(ChatColor.RED + "The spawn2 location is invalid!");
            }
            if (getLobbyLocation(this.plugin) == null) {
                sender.sendMessage(ChatColor.RED + "The corner1 location is invalid!");
            }
            if (getSecondCorner(this.plugin) == null) {
                sender.sendMessage(ChatColor.RED + "The corner2 location is invalid!");
            } else if (!open) {
                sender.sendMessage(ChatColor.BLUE + "The event is now open!");
                open = true;
            } else {
                sender.sendMessage(ChatColor.RED + "The event is already open!");
            }
            return true;
        }
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if ((AbstractFight.isInFight(player) || player.hasMetadata("StrikePracticeWaitingQueue")
                    || PvPEvent.isInEvent(player)) && args.length > 0 && !args[0].equalsIgnoreCase("leave")) {
                this.plugin.sendMessage(player, "can-not-do-while-in-match");
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("leave")) {
                if (koth == null || !koth.getTeam1().getMembers().contains(player.getUniqueId())
                        && !koth.getTeam2().getMembers().contains(player.getUniqueId())) {
                    for (UUID playerId : joined) {
                        Player targetPlayer = Bukkit.getPlayer(playerId);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "koth-left",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                } else {
                    koth.getTeam1().getMembers().remove(player.getUniqueId());
                    koth.getTeam2().getMembers().remove(player.getUniqueId());
                    this.plugin.clear(player, true, true);
                    for (UUID playerId : joined) {
                        Player targetPlayer = Bukkit.getPlayer(playerId);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "koth-left",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                        this.plugin.getTagManager().removeFromTeams(player);
                    }
                }
                if (!joined.contains(player.getUniqueId())) {
                    this.plugin.sendMessage(player, "koth-left", MapUtil.mapOf("<player>", player.getName()));
                }
                joined.remove(player.getUniqueId());
                return true;
            }
            if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("join")) {
                if (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)) {
                    this.plugin.sendMessage(player, "can-not-do-while-in-match");
                    return true;
                }
                if (!open) {
                    this.plugin.sendMessage(player, "koth-has-not-started");
                    return true;
                }
                if (koth != null && koth.hasStarted()) {
                    if (StrikePractice.getInstance().getConfiguration().getBoolean("koth.anytime-join")) {
                        if (koth != null) {
                            if (koth.hasStarted()) {
                                koth.spawnPlayer(player);
                            } else {
                                this.plugin.sendMessage(player, "koth-has-not-started");
                            }
                        }
                    } else {
                        this.plugin.sendMessage(player, "koth-already-started");
                    }
                } else if (!joined.contains(player.getUniqueId())) {
                    QueueManager.leaveQueue(player, true);
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, false);
                    }
                    joined.add(player.getUniqueId());
                    for (UUID playerId : joined) {
                        Player targetPlayer = Bukkit.getPlayer(playerId);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "koth-joined",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                }
            } else if (args.length > 0 && args[0].equalsIgnoreCase("spawn1")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("koth.spawn1", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.RED + "You have set the spawn1.");
            } else if (args.length > 0 && args[0].equalsIgnoreCase("spawn2")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("koth.spawn2", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.RED + "You have set the spawn2.");
            } else if (args.length > 0 && args[0].equalsIgnoreCase("corner1")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("koth.corner1", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.RED + "You have set the corner1.");
                player.sendMessage(ChatColor.GRAY
                        + "Note: the corners mean the capping area, not the arena corners! Set one a block below and one a few blocks above the ground.");
            } else if (args.length > 0 && args[0].equalsIgnoreCase("corner2")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("koth.corner2", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.RED + "You have set the corner2.");
                player.sendMessage(ChatColor.GRAY
                        + "Note: the corners mean the capping area, not the arena corners! Set one a block below and one a few blocks above the ground.");
            } else {
                if (PermissionsManager.hasPermission(player, Permission.KOTH_HOST)) {
                    player.sendMessage(ChatColor.GOLD + "/koth open");
                    player.sendMessage(ChatColor.GOLD + "/koth start <kit>");
                    player.sendMessage(ChatColor.GOLD + "/koth spawn1");
                    player.sendMessage(ChatColor.GOLD + "/koth spawn2");
                    player.sendMessage(ChatColor.GOLD + "/koth corner1");
                    player.sendMessage(ChatColor.GOLD + "/koth corner2");
                    player.sendMessage(ChatColor.GOLD + "/koth stop");
                }
                player.sendMessage(ChatColor.YELLOW + "/koth join");
                player.sendMessage(ChatColor.YELLOW + "/koth leave");
            }
        }
        return false;
    }

    public static boolean tryToStart(CommandSender sender, String[] args, StrikePractice plugin) {
        if (koth != null && koth.hasStarted()) {
            sender.sendMessage("KOTH event has already started!");
            return false;
        }
        BattleKit kit = BattleKit.getKit(args[0]);
        if (kit == null) {
            sender.sendMessage(ChatColor.RED + "Invanlid kit!");
            return false;
        }
        Location location = null;
        Location targetLocation = null;
        Location otherLocation = null;
        Location secondLocation = null;
        try {
            location = getFirstSpawn(plugin);
            targetLocation = getSecondSpawn(plugin);
            otherLocation = getLobbyLocation(plugin);
            secondLocation = getSecondCorner(plugin);
        } catch (Exception ignored) {
            sender.sendMessage(ChatColor.RED
                    + "Invalid locations! Be sure that spawn, corner1 and corner2 are set before starting the event.");
            return false;
        }
        koth = new KOTH(kit, location, targetLocation, otherLocation, secondLocation, getTimer(plugin), plugin);
        koth.start();
        sender.sendMessage(ChatColor.YELLOW + "Starting KoTH...");
        return true;
    }

    private static int getTimer(StrikePractice plugin) {
        return plugin.getConfiguration().getInt("koth.timer");
    }

    private static Location getFirstSpawn(StrikePractice plugin) {
        return getLocation(plugin, "koth.spawn1");
    }

    private static Location getSecondSpawn(StrikePractice plugin) {
        return getLocation(plugin, "koth.spawn2");
    }

    private static Location getLobbyLocation(StrikePractice plugin) {
        return getLocation(plugin, "koth.corner1");
    }

    private static Location getSecondCorner(StrikePractice plugin) {
        return getLocation(plugin, "koth.corner2");
    }

    private static Location getLocation(StrikePractice plugin, String path) {
        Object configuration = plugin.getConfiguration().get(path);
        return configuration != null && configuration instanceof SerializableLocation
                ? ((SerializableLocation) configuration).toLocation() : null;
    }
}
