package ga.strikepractice.hostedevents.sumo;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.brackets.Brackets;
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
public class SumoCommand implements CommandExecutor {

    public static Sumo sumo;

    private static BukkitTask autostart;

    private final StrikePractice plugin;

    public static boolean starting;

    public SumoCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.SUMO_HOST)
                && var4[0].equalsIgnoreCase("start")) {
            if (var4.length > 1) {
                startSumo(var1, var4[1]);
                return true;
            }
            var1.sendMessage(ChatColor.GRAY + "/sumo start <kit>");
        }
        if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.SUMO_HOST)
                && var4[0].equalsIgnoreCase("open")) {
            if (Brackets.getLobbyLocation("sumo") == null) {
                var1.sendMessage(ChatColor.RED + "The sumo lobby is invalid!");
            } else if (sumo == null) {
                var1.sendMessage(ChatColor.BLUE + "The event is now open!");
                sumo = new Sumo(this.plugin);
            } else {
                var1.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.SUMO_HOST)
                && var4[0].equalsIgnoreCase("stop")) {
            if (sumo != null) {
                sumo.stop();
                var1.sendMessage(ChatColor.RED + "Stopped!");
            }
            starting = false;
        } else if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length == 0) {
                if (PermissionsManager.hasPermission(var1, Permission.SUMO_HOST)) {
                    var5.sendMessage(ChatColor.GOLD + "/sumo open");
                    var5.sendMessage(ChatColor.GOLD + "/sumo start <kit>");
                    var5.sendMessage(ChatColor.GOLD + "/sumo stop");
                    var5.sendMessage(ChatColor.GOLD + "/sumo setlobby");
                }
                var5.sendMessage(ChatColor.YELLOW + "/sumo join");
                var5.sendMessage(ChatColor.YELLOW + "/sumo leave");
                return true;
            }
            if (var4[0].equalsIgnoreCase("leave")) {
                if (sumo != null && sumo.getPlayers().containsKey(var5.getName())) {
                    if (sumo.getP1() != null
                            && sumo.getP2() != null
                            && (sumo.getP1().equals(var5.getName())
                                    || sumo.getP2().equals(var5.getName()))) {
                        var5.setHealth(0.0);
                        return true;
                    }
                    for (String var14 : sumo.getPlayers().keySet()) {
                        Player var17 = Bukkit.getPlayer(var14);
                        if (var17 != null) {
                            this.plugin.sendMessage(
                                    var17, "sumo-left", MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                    this.plugin.clear(var5, true, true);
                    sumo.getPlayers().remove(var5.getName());
                    if (!sumo.hasStarted()) {
                        sumo.totalPlayers = sumo.getPlayers().size();
                    }
                    if (autostart != null && !enoughPlayers()) {
                        for (Player var15 : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(var15, Permission.STAFF)) {
                                var15.sendMessage(
                                        ChatColor.RED
                                                + "sumo does not have has enough players to start automatically. Cancelling the sumo.");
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
                if (sumo == null) {
                    this.plugin.sendMessage(var5, "sumo-not-started");
                    return true;
                }
                if (Brackets.getLobbyLocation("sumo") == null) {
                    var5.sendMessage(ChatColor.RED + "Invalid sumo lobby!");
                    return true;
                }
                if (sumo.hasStarted()) {
                    this.plugin.sendMessage(var5, "sumo-already-started");
                } else if (!sumo.getPlayers().containsKey(var5.getName())) {
                    if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                        this.plugin.getSpectatorHandler().removeSpectator(var5, false);
                    }
                    sumo.getPlayers().put(var5.getName(), false);
                    if (!sumo.hasStarted()) {
                        sumo.totalPlayers = sumo.getPlayers().size();
                    }
                    sumo.teleportToLobby(var5);
                    for (String var7 : sumo.getPlayers().keySet()) {
                        Player var8 = Bukkit.getPlayer(var7);
                        if (var8 != null) {
                            this.plugin.sendMessage(
                                    var8, "sumo-joined", MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                    int var10 = this.plugin.getConfiguration().getInt("sumo.auto-start");
                    if (!starting && autostart == null && var10 == sumo.getPlayers().size()) {
                        int var13 =
                                this.plugin
                                        .getConfiguration()
                                        .getInt("sumo.auto-start-after-seconds");
                        for (Player var9 : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(var9, Permission.STAFF)) {
                                var9.sendMessage(
                                        ChatColor.RED
                                                + "Sumo has now "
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
                                                                        + "Starting sumo automatically!");
                                                    }
                                                }
                                                SumoCommand.startSumo(
                                                        Bukkit.getConsoleSender(),
                                                        SumoCommand.this
                                                                .plugin
                                                                .getConfiguration()
                                                                .getString(
                                                                        "automatic-events.sumo-kit"));
                                            }
                                        })
                                        .runTaskLater(this.plugin, 20L * var13);
                    }
                }
            } else if (var4[0].equalsIgnoreCase("setlobby")
                    && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                this.plugin
                        .getConfiguration()
                        .set("sumo.lobby", new SerializableLocation(var5.getLocation()));
                this.plugin.saveConfig();
                var5.sendMessage(ChatColor.BLUE + "Sumo lobby set!");
            }
        }
        return true;
    }

    public static boolean enoughPlayers() {
        return sumo != null && sumo.getPlayers() != null
                ? sumo.hasEnoughPlayers()
                        && sumo.getPlayers().size()
                                >= StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getInt("sumo.auto-start")
                : false;
    }

    public static boolean startSumo(CommandSender var0, String var1) {
        if (sumo == null) {
            var0.sendMessage(ChatColor.RED + "Can't start the sumo! The game is not open.");
        } else if (sumo.hasStarted()) {
            var0.sendMessage(ChatColor.RED + "The event has already started.");
        } else {
            if (sumo.hasEnoughPlayers()) {
                if (autostart != null) {
                    autostart.cancel();
                }
                BattleKit var2 = BattleKit.getKit(var1);
                if (var2 == null) {
                    var0.sendMessage(ChatColor.RED + "Invanlid kit!");
                    return false;
                }
                sumo.setKit(var2);
                sumo.start();
                return true;
            }
            var0.sendMessage(ChatColor.RED + "There are under 2 players in the sumo!");
            sumo.stop();
        }
        return false;
    }
}
