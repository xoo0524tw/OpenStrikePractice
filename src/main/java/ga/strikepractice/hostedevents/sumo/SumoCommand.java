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

    public SumoCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.SUMO_HOST)
                && args[0].equalsIgnoreCase("start")) {
            if (args.length > 1) {
                startSumo(sender, args[1]);
                return true;
            }
            sender.sendMessage(ChatColor.GRAY + "/sumo start <kit>");
        }
        if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.SUMO_HOST)
                && args[0].equalsIgnoreCase("open")) {
            if (Brackets.getLobbyLocation("sumo") == null) {
                sender.sendMessage(ChatColor.RED + "The sumo lobby is invalid!");
            } else if (sumo == null) {
                sender.sendMessage(ChatColor.BLUE + "The event is now open!");
                sumo = new Sumo(this.plugin);
            } else {
                sender.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.SUMO_HOST)
                && args[0].equalsIgnoreCase("stop")) {
            if (sumo != null) {
                sumo.stop();
                sender.sendMessage(ChatColor.RED + "Stopped!");
            }
            starting = false;
        } else if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length == 0) {
                if (PermissionsManager.hasPermission(sender, Permission.SUMO_HOST)) {
                    player.sendMessage(ChatColor.GOLD + "/sumo open");
                    player.sendMessage(ChatColor.GOLD + "/sumo start <kit>");
                    player.sendMessage(ChatColor.GOLD + "/sumo stop");
                    player.sendMessage(ChatColor.GOLD + "/sumo setlobby");
                }
                player.sendMessage(ChatColor.YELLOW + "/sumo join");
                player.sendMessage(ChatColor.YELLOW + "/sumo leave");
                return true;
            }
            if (args[0].equalsIgnoreCase("leave")) {
                if (sumo != null && sumo.getPlayers().containsKey(player.getName())) {
                    if (sumo.getP1() != null && sumo.getP2() != null && (sumo.getP1().equals(player.getName())
                            || sumo.getP2().equals(player.getName()))) {
                        player.setHealth(0.0);
                        return true;
                    }
                    for (String playerName : sumo.getPlayers().keySet()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "sumo-left",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    this.plugin.clear(player, true, true);
                    sumo.getPlayers().remove(player.getName());
                    if (!sumo.hasStarted()) {
                        sumo.totalPlayers = sumo.getPlayers().size();
                    }
                    if (autostart != null && !enoughPlayers()) {
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                                onlinePlayer.sendMessage(ChatColor.RED
                                        + "sumo does not have has enough players to start automatically. Cancelling the sumo.");
                            }
                        }
                        autostart.cancel();
                    }
                }
                return true;
            }
            if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
                return true;
            }
            if (AbstractFight.isInFight(player) || player.hasMetadata("StrikePracticeWaitingQueue")
                    || PvPEvent.isInEvent(player)) {
                this.plugin.sendMessage(player, "can-not-do-while-in-match");
                return true;
            }
            if (args[0].equalsIgnoreCase("join")) {
                if (sumo == null) {
                    this.plugin.sendMessage(player, "sumo-not-started");
                    return true;
                }
                if (Brackets.getLobbyLocation("sumo") == null) {
                    player.sendMessage(ChatColor.RED + "Invalid sumo lobby!");
                    return true;
                }
                if (sumo.hasStarted()) {
                    this.plugin.sendMessage(player, "sumo-already-started");
                } else if (!sumo.getPlayers().containsKey(player.getName())) {
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, false);
                    }
                    sumo.getPlayers().put(player.getName(), false);
                    if (!sumo.hasStarted()) {
                        sumo.totalPlayers = sumo.getPlayers().size();
                    }
                    sumo.teleportToLobby(player);
                    for (String playerName : sumo.getPlayers().keySet()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "sumo-joined",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    int sumoAutoStart = this.plugin.getConfiguration().getInt("sumo.auto-start");
                    if (!starting && autostart == null && sumoAutoStart == sumo.getPlayers().size()) {
                        int sumoAutoStartAfterSeconds =
                                this.plugin.getConfiguration().getInt("sumo.auto-start-after-seconds");
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                                onlinePlayer.sendMessage(ChatColor.RED + "Sumo has now "
                                        + sumoAutoStart + " players, starting it automatically in "
                                        + sumoAutoStartAfterSeconds + " seconds.");
                            }
                        }
                        autostart = (new BukkitRunnable() {
                            public void run() {
                                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                                    if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                                        onlinePlayer.sendMessage(ChatColor.RED + "Starting sumo automatically!");
                                    }
                                }
                                SumoCommand.startSumo(Bukkit.getConsoleSender(), SumoCommand.this
                                        .plugin.getConfiguration().getString("automatic-events.sumo-kit"));
                            }
                        }).runTaskLater(this.plugin, 20L * sumoAutoStartAfterSeconds);
                    }
                }
            } else if (args[0].equalsIgnoreCase("setlobby")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("sumo.lobby", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.BLUE + "Sumo lobby set!");
            }
        }
        return true;
    }

    public static boolean enoughPlayers() {
        return sumo != null && sumo.getPlayers() != null ? sumo.hasEnoughPlayers() && sumo.getPlayers().size()
                >= StrikePractice.getInstance().getConfiguration().getInt("sumo.auto-start") : false;
    }

    public static boolean startSumo(CommandSender sender, String kitName) {
        if (sumo == null) {
            sender.sendMessage(ChatColor.RED + "Can't start the sumo! The game is not open.");
        } else if (sumo.hasStarted()) {
            sender.sendMessage(ChatColor.RED + "The event has already started.");
        } else {
            if (sumo.hasEnoughPlayers()) {
                if (autostart != null) {
                    autostart.cancel();
                }
                BattleKit kit = BattleKit.getKit(kitName);
                if (kit == null) {
                    sender.sendMessage(ChatColor.RED + "Invanlid kit!");
                    return false;
                }
                sumo.setKit(kit);
                sumo.start();
                return true;
            }
            sender.sendMessage(ChatColor.RED + "There are under 2 players in the sumo!");
            sumo.stop();
        }
        return false;
    }
}
