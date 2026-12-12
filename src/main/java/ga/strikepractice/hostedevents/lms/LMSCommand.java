package ga.strikepractice.hostedevents.lms;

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
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.HashSet;

@CommandCompleter(firstArgument = {"join", "leave", "setspawn"})
public class LMSCommand implements CommandExecutor {
    public static final String lmsWaiting = "ToppeBattlesLmsWaiting";
    public static LMS lms;
    public static boolean open;

    public static HashSet<String> joined = new HashSet<>();

    private final StrikePractice plugin;

    public LMSCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    private static Location getSpawn(StrikePractice plugin) {
        SerializableLocation serializableLocation =
                (SerializableLocation) plugin.getConfiguration().get("lms.spawn");
        return serializableLocation != null ? serializableLocation.toLocation() : null;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 1 && args[0].equalsIgnoreCase("start")
                && PermissionsManager.hasPermission(sender, Permission.LMS_HOST)) {
            tryToStart(sender, args, this.plugin);
        } else if (args.length == 0) {
            if (PermissionsManager.hasPermission(sender, Permission.LMS_HOST)) {
                sender.sendMessage(ChatColor.GOLD + "/lms open");
                sender.sendMessage(ChatColor.GOLD + "/lms stop");
                sender.sendMessage(ChatColor.GOLD + "/lms start <kit>");
                sender.sendMessage(ChatColor.GOLD + "/lms setspawn");
            }
            sender.sendMessage(ChatColor.YELLOW + "/lms join");
            sender.sendMessage(ChatColor.YELLOW + "/lms leave");
        } else if (args[0].equalsIgnoreCase("stop")
                && PermissionsManager.hasPermission(sender, Permission.LMS_HOST)) {
            if (lms != null) {
                lms.stop();
                joined.clear();
                sender.sendMessage(ChatColor.RED + "Stopped!");
            }
            open = false;
        } else if (args[0].equalsIgnoreCase("open")
                && PermissionsManager.hasPermission(sender, Permission.LMS_HOST)) {
            if (getSpawn(this.plugin) == null) {
                sender.sendMessage(ChatColor.RED + "The LMS spawn is invalid!");
            } else if (!open) {
                sender.sendMessage(ChatColor.BLUE + "The event is now open!");
                open = true;
            } else {
                sender.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (sender instanceof Player) {
            Player player = (Player) sender;
            if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
                return true;
            }
            if (args[0].equalsIgnoreCase("leave")) {
                player.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                if (joined.contains(player.getName())) {
                    if (lms != null && lms.hasStarted()) {
                        player.setHealth(0.0);
                    }
                    for (String playerName : joined) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "lms-left",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    joined.remove(player.getName());
                    return true;
                }
                if (lms != null && !lms.hasStarted()) {
                    lms.getPlayers().remove(player.getName());
                }
                return true;
            }
            if (AbstractFight.isInFight(player) || player.hasMetadata("StrikePracticeWaitingQueue")
                    || PvPEvent.isInEvent(player)) {
                this.plugin.sendMessage(player, "can-not-do-while-in-match");
                return true;
            }
            if (args[0].equalsIgnoreCase("join")) {
                if (!open) {
                    this.plugin.sendMessage(player, "lms-has-not-started");
                    return true;
                }
                if (!joined.contains(player.getName())) {
                    if (lms != null && lms.hasStarted()) {
                        this.plugin.sendMessage(player, "lms-already-started");
                        return true;
                    }
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, false);
                    }
                    QueueManager.leaveQueue(player, true);
                    joined.add(player.getName());
                    player.setMetadata("ToppeBattlesLmsWaiting", new FixedMetadataValue(this.plugin, true));
                    for (String playerName : joined) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "lms-joined",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                }
            } else if (args[0].equalsIgnoreCase("setspawn")
                    && PermissionsManager.hasPermission(sender, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("lms.spawn", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.RED + "LMS spawn set!");
            }
        }
        return false;
    }

    public static boolean tryToStart(CommandSender sender, String[] parts, StrikePractice plugin) {
        if (lms != null && lms.hasStarted()) {
            if (sender instanceof Player) {
                plugin.sendMessage(sender, "lms-already-started");
            } else {
                sender.sendMessage("LMS event has already started!");
            }
            return false;
        }
        if (getSpawn(plugin) == null) {
            sender.sendMessage(ChatColor.RED + "Invalid lms spawn!");
            return false;
        }
        if (joined.size() >= 2) {
            BattleKit kit = BattleKit.getKit(parts[1]);
            if (kit == null) {
                sender.sendMessage(ChatColor.RED + "Invanlid kit!");
                return false;
            }
            Location spawn = getSpawn(plugin);
            if (spawn != null && Bukkit.getWorld(spawn.getWorld().getName()) != null) {
                lms = new LMS(joined, kit, spawn, plugin);
                lms.start();
                sender.sendMessage("Starting lms...");
                return true;
            }
            sender.sendMessage("The lms spawn is invalid!");
            return false;
        }
        String message = "Can't start, there are under 2 players in the lms.";
        sender.sendMessage(message);
        if (sender instanceof ConsoleCommandSender) {
            for (String playerName : joined) {
                Player player = Bukkit.getPlayer(playerName);
                if (player != null) {
                    player.sendMessage(message);
                    player.chat("/lms leave");
                }
            }
        }
        return false;
    }
}
