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

    public LMSCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    private static Location getSpawn(StrikePractice var0) {
        SerializableLocation var1 = (SerializableLocation) var0.getConfiguration().get("lms.spawn");
        return var1 != null ? var1.toLocation() : null;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length > 1
                && var4[0].equalsIgnoreCase("start")
                && PermissionsManager.hasPermission(var1, Permission.LMS_HOST)) {
            tryToStart(var1, var4, this.plugin);
        } else if (var4.length == 0) {
            if (PermissionsManager.hasPermission(var1, Permission.LMS_HOST)) {
                var1.sendMessage(ChatColor.GOLD + "/lms open");
                var1.sendMessage(ChatColor.GOLD + "/lms stop");
                var1.sendMessage(ChatColor.GOLD + "/lms start <kit>");
                var1.sendMessage(ChatColor.GOLD + "/lms setspawn");
            }
            var1.sendMessage(ChatColor.YELLOW + "/lms join");
            var1.sendMessage(ChatColor.YELLOW + "/lms leave");
        } else if (var4[0].equalsIgnoreCase("stop")
                && PermissionsManager.hasPermission(var1, Permission.LMS_HOST)) {
            if (lms != null) {
                lms.stop();
                joined.clear();
                var1.sendMessage(ChatColor.RED + "Stopped!");
            }
            open = false;
        } else if (var4[0].equalsIgnoreCase("open")
                && PermissionsManager.hasPermission(var1, Permission.LMS_HOST)) {
            if (getSpawn(this.plugin) == null) {
                var1.sendMessage(ChatColor.RED + "The LMS spawn is invalid!");
            } else if (!open) {
                var1.sendMessage(ChatColor.BLUE + "The event is now open!");
                open = true;
            } else {
                var1.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (Party.getParty(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-party");
                return true;
            }
            if (var4[0].equalsIgnoreCase("leave")) {
                var5.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                if (joined.contains(var5.getName())) {
                    if (lms != null && lms.hasStarted()) {
                        var5.setHealth(0.0);
                    }
                    for (String var10 : joined) {
                        Player var11 = Bukkit.getPlayer(var10);
                        if (var11 != null) {
                            this.plugin.sendMessage(
                                    var11, "lms-left", MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                    joined.remove(var5.getName());
                    return true;
                }
                if (lms != null && !lms.hasStarted()) {
                    lms.getPlayers().remove(var5.getName());
                }
                return true;
            }
            if (AbstractFight.isInFight(var5)
                    || var5.hasMetadata("StrikePracticeWaitingQueue")
                    || PvPEvent.isInEvent(var5)) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-match");
                return true;
            }
            if (var4[0].equalsIgnoreCase("join")) {
                if (!open) {
                    this.plugin.sendMessage(var5, "lms-has-not-started");
                    return true;
                }
                if (!joined.contains(var5.getName())) {
                    if (lms != null && lms.hasStarted()) {
                        this.plugin.sendMessage(var5, "lms-already-started");
                        return true;
                    }
                    if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                        this.plugin.getSpectatorHandler().removeSpectator(var5, false);
                    }
                    QueueManager.leaveQueue(var5, true);
                    joined.add(var5.getName());
                    var5.setMetadata(
                            "ToppeBattlesLmsWaiting", new FixedMetadataValue(this.plugin, true));
                    for (String var7 : joined) {
                        Player var8 = Bukkit.getPlayer(var7);
                        if (var8 != null) {
                            this.plugin.sendMessage(
                                    var8, "lms-joined", MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                }
            } else if (var4[0].equalsIgnoreCase("setspawn")
                    && PermissionsManager.hasPermission(var1, Permission.ADMIN)) {
                this.plugin
                        .getConfiguration()
                        .set("lms.spawn", new SerializableLocation(var5.getLocation()));
                this.plugin.saveConfig();
                var5.sendMessage(ChatColor.RED + "LMS spawn set!");
            }
        }
        return false;
    }

    public static boolean tryToStart(CommandSender var0, String[] var1, StrikePractice var2) {
        if (lms != null && lms.hasStarted()) {
            if (var0 instanceof Player) {
                var2.sendMessage(var0, "lms-already-started");
            } else {
                var0.sendMessage("LMS event has already started!");
            }
            return false;
        } else {
            if (getSpawn(var2) == null) {
                var0.sendMessage(ChatColor.RED + "Invalid lms spawn!");
                return false;
            }
            if (joined.size() >= 2) {
                BattleKit var7 = BattleKit.getKit(var1[1]);
                if (var7 == null) {
                    var0.sendMessage(ChatColor.RED + "Invanlid kit!");
                    return false;
                } else {
                    Location var8 = getSpawn(var2);
                    if (var8 != null && Bukkit.getWorld(var8.getWorld().getName()) != null) {
                        lms = new LMS(joined, var7, var8, var2);
                        lms.start();
                        var0.sendMessage("Starting lms...");
                        return true;
                    } else {
                        var0.sendMessage("The lms spawn is invalid!");
                        return false;
                    }
                }
            } else {
                String var3 = "Can't start, there are under 2 players in the lms.";
                var0.sendMessage(var3);
                if (var0 instanceof ConsoleCommandSender) {
                    for (String var5 : joined) {
                        Player var6 = Bukkit.getPlayer(var5);
                        if (var6 != null) {
                            var6.sendMessage(var3);
                            var6.chat("/lms leave");
                        }
                    }
                }
                return false;
            }
        }
    }
}
