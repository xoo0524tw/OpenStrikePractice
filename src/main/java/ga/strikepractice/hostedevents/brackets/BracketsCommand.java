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

    public BracketsCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.BRACKETS_HOST)
                && args[0].equalsIgnoreCase("start")) {
            if (args.length > 1) {
                startBrackets(sender, args[1]);
                return true;
            }
            sender.sendMessage(ChatColor.GRAY + "/Brackets start <kit>");
        }
        if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.BRACKETS_HOST)
                && args[0].equalsIgnoreCase("open")) {
            if (Brackets.getLobbyLocation("brackets") == null) {
                sender.sendMessage(ChatColor.RED + "The brackets lobby is invalid!");
            } else if (brackets == null) {
                sender.sendMessage(ChatColor.BLUE + "The event is now open!");
                brackets = new Brackets(this.plugin);
            } else {
                sender.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.BRACKETS_HOST)
                && args[0].equalsIgnoreCase("stop")) {
            if (brackets != null) {
                brackets.stop();
                sender.sendMessage(ChatColor.RED + "Stopped!");
            }
            starting = false;
        } else if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length == 0) {
                if (PermissionsManager.hasPermission(sender, Permission.BRACKETS_HOST)) {
                    player.sendMessage(ChatColor.GOLD + "/Brackets open");
                    player.sendMessage(ChatColor.GOLD + "/Brackets start <kit>");
                    player.sendMessage(ChatColor.GOLD + "/Brackets stop");
                    player.sendMessage(ChatColor.GOLD + "/Brackets setlobby");
                }
                player.sendMessage(ChatColor.YELLOW + "/Brackets join");
                player.sendMessage(ChatColor.YELLOW + "/Brackets leave");
                return true;
            }
            if (args[0].equalsIgnoreCase("leave")) {
                if (brackets != null && brackets.getPlayers().containsKey(player.getName())) {
                    if (brackets.getP1() != null && brackets.getP2() != null
                            && (brackets.getP1().equals(player.getName())
                            || brackets.getP2().equals(player.getName()))) {
                        player.setHealth(0.0);
                        return true;
                    }
                    for (String playerName : brackets.getPlayers().keySet()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "brackets-left",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                    brackets.getPlayers().remove(player.getName());
                    if (!brackets.hasStarted()) {
                        brackets.totalPlayers = brackets.getPlayers().size();
                    }
                    if (autostart != null && !enoughPlayers()) {
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                                onlinePlayer.sendMessage(ChatColor.RED
                                        + "Brackets does not have has enough players to start automatically. Cancelling the brackets.");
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
                if (brackets == null) {
                    this.plugin.sendMessage(player, "brackets-not-started");
                    return true;
                }
                if (Brackets.getLobbyLocation("brackets") == null) {
                    player.sendMessage(ChatColor.RED + "Invalid brackets lobby!");
                    return true;
                }
                if (brackets.hasStarted()) {
                    this.plugin.sendMessage(player, "brackets-already-started");
                } else if (!brackets.getPlayers().containsKey(player.getName())) {
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, false);
                    }
                    brackets.getPlayers().put(player.getName(), false);
                    if (!brackets.hasStarted()) {
                        brackets.totalPlayers = brackets.getPlayers().size();
                    }
                    brackets.teleportToLobby(player);
                    for (String playerName : brackets.getPlayers().keySet()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "brackets-joined",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    int bracketsAutoStart = this.plugin.getConfiguration().getInt("brackets.auto-start");
                    if (!starting && autostart == null && bracketsAutoStart == brackets.getPlayers().size()
                            && AutomaticEventTask.runningEvents.keySet().stream()
                            .noneMatch(event -> event.getType() == AutomaticEventType.BRACKETS)) {
                        int bracketsAutoStartAfterSeconds =
                                this.plugin.getConfiguration().getInt("brackets.auto-start-after-seconds");
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                                onlinePlayer.sendMessage(ChatColor.RED + "Brackets has "
                                        + bracketsAutoStart + " players, starting it automatically in "
                                        + bracketsAutoStartAfterSeconds + " seconds.");
                            }
                        }
                        autostart = (new BukkitRunnable() {
                            public void run() {
                                notifyStaffOfAutoStart();
                                BracketsCommand.startBrackets(Bukkit.getConsoleSender(), BracketsCommand.this
                                        .plugin.getConfiguration().getString("automatic-events.brackets-kit"));
                            }
                        }).runTaskLater(this.plugin, 20L * bracketsAutoStartAfterSeconds);
                    }
                }
            } else if (args[0].equalsIgnoreCase("setlobby")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration()
                        .set("brackets.lobby", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.BLUE + "Brackets lobby set!");
            }
        }
        return true;
    }

    public static boolean enoughPlayers() {
        return brackets != null && brackets.getPlayers() != null ? brackets.hasEnoughPlayers()
                && brackets.getPlayers().size() >= StrikePractice.getInstance()
                .getConfiguration().getInt("brackets.auto-start") : false;
    }

    public static boolean startBrackets(CommandSender sender, String kitName) {
        if (brackets == null) {
            sender.sendMessage(ChatColor.RED + "Can't start the brackets! The game is not open.");
        } else if (brackets.hasStarted()) {
            sender.sendMessage(ChatColor.RED + "The event has already started.");
        } else {
            if (brackets.hasEnoughPlayers()) {
                if (autostart != null) {
                    autostart.cancel();
                    autostart = null;
                }
                BattleKit kit = BattleKit.getKit(kitName);
                if (kit == null) {
                    sender.sendMessage(ChatColor.RED + "Invanlid kit!");
                    return false;
                }
                brackets.setKit(kit);
                brackets.start();
                return true;
            }
            sender.sendMessage(ChatColor.RED + "There are under 2 players in the brackets!");
            brackets.stop();
        }
        return false;
    }

    private void notifyStaffOfAutoStart() {
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                onlinePlayer.sendMessage(ChatColor.RED + "Starting brackets automatically!");
            }
        }
    }
}
