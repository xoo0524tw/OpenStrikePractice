package ga.strikepractice.hostedevents.brackets;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEventTask;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEventType;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

@CommandCompleter(firstArgument = {"join", "leave", "setlobby"})
public class BracketsCommand implements CommandExecutor {

    public static Brackets brackets;

    private static BukkitTask autostart;

    private final StrikePractice plugin;

    public static boolean starting;

    public BracketsCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.BRACKETS_HOST)
                && var4[0].equalsIgnoreCase("start")) {
            if (var4.length > 1) {
                startBrackets(var1, var4[1]);
                return true;
            }
            var1.sendMessage(ChatColor.GRAY + "/Brackets start <kit>");
        }
        if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.BRACKETS_HOST)
                && var4[0].equalsIgnoreCase("open")) {
            if (Brackets.getLobbyLocation("brackets") == null) {
                var1.sendMessage(ChatColor.RED + "The brackets lobby is invalid!");
            } else if (brackets == null) {
                var1.sendMessage(ChatColor.BLUE + "The event is now open!");
                brackets = new Brackets(this.plugin);
            } else {
                var1.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.BRACKETS_HOST)
                && var4[0].equalsIgnoreCase("stop")) {
            if (brackets != null) {
                brackets.stop();
                var1.sendMessage(ChatColor.RED + "Stopped!");
            }
            starting = false;
        } else if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length == 0) {
                if (PermissionsManager.hasPermission(var1, Permission.BRACKETS_HOST)) {
                    var5.sendMessage(ChatColor.GOLD + "/Brackets open");
                    var5.sendMessage(ChatColor.GOLD + "/Brackets start <kit>");
                    var5.sendMessage(ChatColor.GOLD + "/Brackets stop");
                    var5.sendMessage(ChatColor.GOLD + "/Brackets setlobby");
                }
                var5.sendMessage(ChatColor.YELLOW + "/Brackets join");
                var5.sendMessage(ChatColor.YELLOW + "/Brackets leave");
                return true;
            }
            if (var4[0].equalsIgnoreCase("leave")) {
                if (brackets != null && brackets.getPlayers().containsKey(var5.getName())) {
                    if (brackets.getP1() != null
                            && brackets.getP2() != null
                            && (brackets.getP1().equals(var5.getName())
                                    || brackets.getP2().equals(var5.getName()))) {
                        var5.setHealth(0.0);
                        return true;
                    }
                    for (String var14 : brackets.getPlayers().keySet()) {
                        Player var17 = Bukkit.getPlayer(var14);
                        if (var17 != null) {
                            this.plugin.sendMessage(
                                    var17,
                                    "brackets-left",
                                    MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                    this.plugin.getSpectatorHandler().removeSpectator(var5, true);
                    brackets.getPlayers().remove(var5.getName());
                    if (!brackets.hasStarted()) {
                        brackets.totalPlayers = brackets.getPlayers().size();
                    }
                    if (autostart != null && !enoughPlayers()) {
                        for (Player var15 : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(var15, Permission.STAFF)) {
                                var15.sendMessage(
                                        ChatColor.RED
                                                + "Brackets does not have has enough players to start automatically. Cancelling the brackets.");
                            }
                        }
                        autostart.cancel();
                    }
                }
                return true;
            }
            if (Party.getParty(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-party");
                return true;
            }
            if (AbstractFight.isInFight(var5)
                    || var5.hasMetadata("StrikePracticeWaitingQueue")
                    || PvPEvent.isInEvent(var5)) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-match");
                return true;
            }
            if (var4[0].equalsIgnoreCase("join")) {
                if (brackets == null) {
                    this.plugin.sendMessage(var5, "brackets-not-started");
                    return true;
                }
                if (Brackets.getLobbyLocation("brackets") == null) {
                    var5.sendMessage(ChatColor.RED + "Invalid brackets lobby!");
                    return true;
                }
                if (brackets.hasStarted()) {
                    this.plugin.sendMessage(var5, "brackets-already-started");
                } else if (!brackets.getPlayers().containsKey(var5.getName())) {
                    if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                        this.plugin.getSpectatorHandler().removeSpectator(var5, false);
                    }
                    brackets.getPlayers().put(var5.getName(), false);
                    if (!brackets.hasStarted()) {
                        brackets.totalPlayers = brackets.getPlayers().size();
                    }
                    brackets.teleportToLobby(var5);
                    for (String var7 : brackets.getPlayers().keySet()) {
                        Player var8 = Bukkit.getPlayer(var7);
                        if (var8 != null) {
                            this.plugin.sendMessage(
                                    var8,
                                    "brackets-joined",
                                    MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                    int var10 = this.plugin.getConfiguration().getInt("brackets.auto-start");
                    if (!starting
                            && autostart == null
                            && var10 == brackets.getPlayers().size()
                            && AutomaticEventTask.runningEvents.keySet().stream()
                                    .noneMatch(var0 -> var0.getType() == AutomaticEventType.yk)) {
                        int var13 =
                                this.plugin
                                        .getConfiguration()
                                        .getInt("brackets.auto-start-after-seconds");
                        for (Player var9 : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(var9, Permission.STAFF)) {
                                var9.sendMessage(
                                        ChatColor.RED
                                                + "Brackets has "
                                                + var10
                                                + " players, starting it automatically in "
                                                + var13
                                                + " seconds.");
                            }
                        }
                        autostart =
                                (new BukkitRunnable() {

                                            public void run() {
                                                for (Player var2x : Bukkit.getOnlinePlayers()) {
                                                    if (PermissionsManager.hasPermission(
                                                            var2x, Permission.STAFF)) {
                                                        var2x.sendMessage(
                                                                ChatColor.RED
                                                                        + "Starting brackets automatically!");
                                                    }
                                                }
                                                BracketsCommand.startBrackets(
                                                        Bukkit.getConsoleSender(),
                                                        BracketsCommand.this
                                                                .plugin
                                                                .getConfiguration()
                                                                .getString(
                                                                        "automatic-events.brackets-kit"));
                                            }
                                        })
                                        .runTaskLater(this.plugin, 20L * var13);
                    }
                }
            } else if (var4[0].equalsIgnoreCase("setlobby")
                    && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                this.plugin
                        .getConfiguration()
                        .set("brackets.lobby", new SerializableLocation(var5.getLocation()));
                this.plugin.saveConfig();
                var5.sendMessage(ChatColor.BLUE + "Brackets lobby set!");
            }
        }
        return true;
    }

    public static boolean enoughPlayers() {
        return brackets != null && brackets.getPlayers() != null
                ? brackets.hasEnoughPlayers()
                        && brackets.getPlayers().size()
                                >= StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getInt("brackets.auto-start")
                : false;
    }

    public static boolean startBrackets(CommandSender var0, String var1) {
        if (brackets == null) {
            var0.sendMessage(ChatColor.RED + "Can't start the brackets! The game is not open.");
        } else if (brackets.hasStarted()) {
            var0.sendMessage(ChatColor.RED + "The event has already started.");
        } else {
            if (brackets.hasEnoughPlayers()) {
                if (autostart != null) {
                    autostart.cancel();
                    autostart = null;
                }
                BattleKit var2 = BattleKit.getKit(var1);
                if (var2 == null) {
                    var0.sendMessage(ChatColor.RED + "Invanlid kit!");
                    return false;
                }
                brackets.setKit(var2);
                brackets.start();
                return true;
            }
            var0.sendMessage(ChatColor.RED + "There are under 2 players in the brackets!");
            brackets.stop();
        }
        return false;
    }
}
