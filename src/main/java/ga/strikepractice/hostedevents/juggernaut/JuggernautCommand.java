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

    public JuggernautCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length > 3
                && var4[0].equalsIgnoreCase("start")
                && PermissionsManager.hasPermission(var1, Permission.JUGGERNAUT_HOST)) {
            tryToStart(var1, var4, this.plugin);
        } else if (var4.length == 0) {
            if (PermissionsManager.hasPermission(var1, Permission.JUGGERNAUT_HOST)) {
                var1.sendMessage(ChatColor.GOLD + "/juggernaut open");
                var1.sendMessage(
                        ChatColor.GOLD
                                + "/juggernaut start <player|-random> <juggernautkit> <otherskit>");
                var1.sendMessage(ChatColor.GOLD + "/juggernaut setspawn");
                var1.sendMessage(ChatColor.GOLD + "/juggernaut stop");
            }
            var1.sendMessage(ChatColor.YELLOW + "/juggernaut join");
            var1.sendMessage(ChatColor.YELLOW + "/juggernaut leave");
        } else if (var4.length > 0
                && PermissionsManager.hasPermission(var1, Permission.JUGGERNAUT_HOST)
                && var4[0].equalsIgnoreCase("stop")) {
            if (juggernaut != null) {
                juggernaut.stop();
                juggernautRandom.clear();
                var1.sendMessage(ChatColor.RED + "Stopped!");
            }
            open = false;
        } else if (var4[0].equalsIgnoreCase("open")
                && PermissionsManager.hasPermission(var1, Permission.JUGGERNAUT_HOST)) {
            if (!open) {
                var1.sendMessage(ChatColor.BLUE + "The event is now open!");
                open = true;
            } else {
                var1.sendMessage(ChatColor.RED + "The event is already open!");
            }
        } else if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4[0].equalsIgnoreCase("leave")) {
                if (juggernaut != null && juggernaut.getJuggernautName().equals(var5.getName())) {
                    juggernaut.onJuggernautKilled(var5.getName());
                    return true;
                }
                if (var5.hasMetadata("StrikePracticeJuggernaut")) {
                    this.plugin.clear(var5, true, true);
                    var5.removeMetadata("StrikePracticeJuggernaut", this.plugin);
                }
                if (juggernautRandom.contains(var5.getName())) {
                    var5.sendMessage(ChatColor.GOLD + "You won't become the juggernaut.");
                    juggernautRandom.remove(var5.getName());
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
                if (AbstractFight.getCurrentFight(var5) != null || PvPEvent.isInEvent(var5)) {
                    this.plugin.sendMessage(var5, "can-not-do-while-in-match");
                    return true;
                }
                if (!open) {
                    this.plugin.sendMessage(var5, "juggernaut-not-open");
                    return true;
                }
                if (juggernaut == null || !juggernaut.hasStarted()) {
                    this.plugin.sendMessage(var5, "juggernaut-not-started");
                    if (!juggernautRandom.contains(var5.getName())) {
                        juggernautRandom.add(var5.getName());
                    }
                    this.plugin.sendMessage(var5, "juggernaut-chance");
                    return true;
                }
                juggernaut.addPlayer(var5);
            } else if (var4[0].equalsIgnoreCase("setspawn")
                    && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                this.plugin
                        .getConfiguration()
                        .set("juggernaut.spawn", new SerializableLocation(var5.getLocation()));
                this.plugin.saveConfig();
                var5.sendMessage(ChatColor.RED + "Juggernaut spawn set!");
            } else {
                if (PermissionsManager.hasPermission(var5, Permission.JUGGERNAUT_HOST)) {
                    var5.sendMessage(ChatColor.GOLD + "/juggernaut open");
                    var5.sendMessage(
                            ChatColor.GOLD
                                    + "/juggernaut start <player|-random> <juggernautkit> <otherskit>");
                    var5.sendMessage(ChatColor.GOLD + "/juggernaut setspawn");
                    var5.sendMessage(ChatColor.GOLD + "/juggernaut stop");
                }
                var5.sendMessage(ChatColor.YELLOW + "/juggernaut join");
                var5.sendMessage(ChatColor.YELLOW + "/juggernaut leave");
            }
        }
        return false;
    }

    public static boolean tryToStart(CommandSender var0, String[] var1, StrikePractice var2) {
        if (juggernaut != null && juggernaut.hasStarted()) {
            var0.sendMessage("Juggernaut event has already started!");
            return false;
        }
        BattleKit var3 = BattleKit.getKit(var1[2]);
        BattleKit var4 = BattleKit.getKit(var1[3]);
        if (var3 != null && var4 != null) {
            String var5 = var1[1];
            if (var1[1].equalsIgnoreCase("-random")) {
                var5 = randomJuggernaut();
            }
            if (var5 == null) {
                var0.sendMessage(ChatColor.RED + "That player is not online!");
                return false;
            }
            Player var6 = Bukkit.getPlayer(var5);
            if (var6 == null) {
                var0.sendMessage(ChatColor.RED + "That player is not online!");
                return false;
            }
            if (var6 != null
                    && Party.getParty(var6) == null
                    && AbstractFight.getCurrentFight(var6) == null
                    && !PvPEvent.isInEvent(var6)) {
                Location var7 = getSpawn(var2);
                if (var7 != null && Bukkit.getWorld(var7.getWorld().getName()) != null) {
                    var0.sendMessage(ChatColor.GREEN + "Starting juggernaut...");
                    juggernaut = new Juggernaut(var6.getName(), var3, var4, var7, var2);
                    juggernaut.start();
                    for (String var9 : juggernautRandom) {
                        Player var10 = Bukkit.getPlayer(var9);
                        if (var10 != null
                                && Party.getParty(var10) == null
                                && AbstractFight.getCurrentFight(var10) == null
                                && !PvPEvent.isInEvent(var10)) {
                            juggernaut.addPlayer(var10);
                        }
                    }
                    juggernautRandom.clear();
                    return true;
                }
                var0.sendMessage("The juggernaut spawn is invalid!");
            } else {
                var0.sendMessage(
                        ChatColor.RED + "That player is currently in a party, fight, or event!");
            }
            return false;
        } else {
            var0.sendMessage(ChatColor.RED + "Invalid kit!");
            return false;
        }
    }

    private static Location getSpawn(StrikePractice var0) {
        Object var1 = var0.getConfiguration().get("juggernaut.spawn");
        if (!(var1 instanceof SerializableLocation)) {
            String var2 = "juggernaut.spawn is missing. Set it with /juggernaut setspawn";
            Bukkit.getLogger().warning(var2);
            Bukkit.broadcast(var0.getPrefix() + " [admin] " + var2, Permission.ADMIN.getNode());
            return null;
        } else {
            return ((SerializableLocation) var1).toLocation();
        }
    }

    public static String randomJuggernaut() {
        ArrayList var0 = new ArrayList();
        for (String var2 : juggernautRandom) {
            Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null
                    && Party.getParty(var3) == null
                    && AbstractFight.getCurrentFight(var3) == null
                    && !PvPEvent.isInEvent(var3)) {
                var0.add(var2);
            }
        }
        if (var0.size() == 1) {
            return (String) var0.get(0);
        } else {
            return var0.isEmpty()
                    ? null
                    : (String) var0.get(StrikePractice.random.nextInt(var0.size()));
        }
    }
}
