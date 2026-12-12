package ga.strikepractice.hostedevents.juggernaut;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommandCompleter;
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

@CommandCompleter(firstArgument = {"join", "leave", "setspawn"})
public class JuggernautCommand implements CommandExecutor {
    public static List<String> juggernautRandom = new ArrayList<>();

    public static Juggernaut juggernaut;
    public static boolean open;
    private final StrikePractice plugin;

    public JuggernautCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 3 && args[0].equalsIgnoreCase("start")
                && PermissionsManager.hasPermission(sender, Permission.JUGGERNAUT_HOST)) {
            tryToStart(sender, args, this.plugin);
        } else if (args.length == 0) {
            if (PermissionsManager.hasPermission(sender, Permission.JUGGERNAUT_HOST)) {
                sender.sendMessage(ChatColor.GOLD + "/juggernaut open");
                sender.sendMessage(ChatColor.GOLD
                        + "/juggernaut start <player|-random> <juggernautkit> <otherskit>");
                sender.sendMessage(ChatColor.GOLD + "/juggernaut setspawn");
                sender.sendMessage(ChatColor.GOLD + "/juggernaut stop");
            }
            sender.sendMessage(ChatColor.YELLOW + "/juggernaut join");
            sender.sendMessage(ChatColor.YELLOW + "/juggernaut leave");
        } else if (args.length > 0 && PermissionsManager.hasPermission(sender, Permission.JUGGERNAUT_HOST)
                && args[0].equalsIgnoreCase("stop")) {
            if (juggernaut != null) {
                juggernaut.stop();
                juggernautRandom.clear();
                sender.sendMessage(ChatColor.RED + "Stopped!");
            }
            open = false;
        } else if (args[0].equalsIgnoreCase("open")
                && PermissionsManager.hasPermission(sender, Permission.JUGGERNAUT_HOST)) {
            if (!open) {
                sender.sendMessage(ChatColor.BLUE + "The event is now open!");
                open = true;
            } else {
                sender.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args[0].equalsIgnoreCase("leave")) {
                if (juggernaut != null && juggernaut.getJuggernautName().equals(player.getName())) {
                    juggernaut.onJuggernautKilled(player.getName());
                    return true;
                }
                if (player.hasMetadata("StrikePracticeJuggernaut")) {
                    this.plugin.clear(player, true, true);
                    player.removeMetadata("StrikePracticeJuggernaut", this.plugin);
                }
                if (juggernautRandom.contains(player.getName())) {
                    player.sendMessage(ChatColor.GOLD + "You won't become the juggernaut.");
                    juggernautRandom.remove(player.getName());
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
                if (AbstractFight.getCurrentFight(player) != null || PvPEvent.isInEvent(player)) {
                    this.plugin.sendMessage(player, "can-not-do-while-in-match");
                    return true;
                }
                if (!open) {
                    this.plugin.sendMessage(player, "juggernaut-not-open");
                    return true;
                }
                if (juggernaut == null || !juggernaut.hasStarted()) {
                    this.plugin.sendMessage(player, "juggernaut-not-started");
                    if (!juggernautRandom.contains(player.getName())) {
                        juggernautRandom.add(player.getName());
                    }
                    this.plugin.sendMessage(player, "juggernaut-chance");
                    return true;
                }
                juggernaut.addPlayer(player);
            } else if (args[0].equalsIgnoreCase("setspawn")
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration()
                        .set("juggernaut.spawn", new SerializableLocation(player.getLocation()));
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.RED + "Juggernaut spawn set!");
            } else {
                if (PermissionsManager.hasPermission(player, Permission.JUGGERNAUT_HOST)) {
                    player.sendMessage(ChatColor.GOLD + "/juggernaut open");
                    player.sendMessage(ChatColor.GOLD
                            + "/juggernaut start <player|-random> <juggernautkit> <otherskit>");
                    player.sendMessage(ChatColor.GOLD + "/juggernaut setspawn");
                    player.sendMessage(ChatColor.GOLD + "/juggernaut stop");
                }
                player.sendMessage(ChatColor.YELLOW + "/juggernaut join");
                player.sendMessage(ChatColor.YELLOW + "/juggernaut leave");
            }
        }
        return false;
    }

    public static boolean tryToStart(CommandSender sender, String[] args, StrikePractice plugin) {
        if (juggernaut != null && juggernaut.hasStarted()) {
            sender.sendMessage("Juggernaut event has already started!");
            return false;
        }
        BattleKit kit = BattleKit.getKit(args[2]);
        BattleKit selectedKit = BattleKit.getKit(args[3]);
        if (!(kit != null && selectedKit != null)) {
            sender.sendMessage(ChatColor.RED + "Invalid kit!");
            return false;
        }

        String playerName = args[1];
        if (args[1].equalsIgnoreCase("-random")) {
            playerName = randomJuggernaut();
        }
        if (playerName == null) {
            sender.sendMessage(ChatColor.RED + "That player is not online!");
            return false;
        }
        Player player = Bukkit.getPlayer(playerName);
        if (player == null) {
            sender.sendMessage(ChatColor.RED + "That player is not online!");
            return false;
        }
        if (player != null && Party.getParty(player) == null && AbstractFight.getCurrentFight(player) == null
                && !PvPEvent.isInEvent(player)) {
            Location spawn = getSpawn(plugin);
            if (spawn != null && Bukkit.getWorld(spawn.getWorld().getName()) != null) {
                sender.sendMessage(ChatColor.GREEN + "Starting juggernaut...");
                juggernaut = new Juggernaut(player.getName(), kit, selectedKit, spawn, plugin);
                juggernaut.start();
                for (String currentPlayerName : juggernautRandom) {
                    Player targetPlayer = Bukkit.getPlayer(currentPlayerName);
                    if (targetPlayer != null && Party.getParty(targetPlayer) == null
                            && AbstractFight.getCurrentFight(targetPlayer) == null
                            && !PvPEvent.isInEvent(targetPlayer)) {
                        juggernaut.addPlayer(targetPlayer);
                    }
                }
                juggernautRandom.clear();
                return true;
            }
            sender.sendMessage("The juggernaut spawn is invalid!");
        } else {
            sender.sendMessage(ChatColor.RED + "That player is currently in a party, fight, or event!");
        }
        return false;
    }

    private static Location getSpawn(StrikePractice plugin) {
        Object juggernautSpawn = plugin.getConfiguration().get("juggernaut.spawn");
        if ((juggernautSpawn instanceof SerializableLocation)) {
            return ((SerializableLocation) juggernautSpawn).toLocation();
        }

        String warning = "juggernaut.spawn is missing. Set it with /juggernaut setspawn";
        Bukkit.getLogger().warning(warning);
        Bukkit.broadcast(plugin.getPrefix() + " [admin] " + warning, Permission.ADMIN.getNode());
        return null;
    }

    public static String randomJuggernaut() {
        ArrayList<String> candidateNames = new ArrayList<>();
        for (String playerName : juggernautRandom) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null && Party.getParty(player) == null
                    && AbstractFight.getCurrentFight(player) == null && !PvPEvent.isInEvent(player)) {
                candidateNames.add(playerName);
            }
        }
        if (candidateNames.size() == 1) {
            return candidateNames.get(0);
        }
        return candidateNames.isEmpty() ? null
                : candidateNames.get(StrikePractice.random.nextInt(candidateNames.size()));
    }
}
