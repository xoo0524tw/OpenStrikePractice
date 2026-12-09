package ga.strikepractice.hostedevents;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.events.PlayerHostEvent;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEvent;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.hostedevents.juggernaut.JuggernautCommand;
import ga.strikepractice.hostedevents.koth.KOTHCommand;
import ga.strikepractice.hostedevents.lms.LMSCommand;
import ga.strikepractice.hostedevents.sumo.SumoCommand;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.Callback;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SimpleKitSelector;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class EventCommand implements CommandExecutor, TabCompleter {

    private final StrikePractice plugin;

    public EventCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        boolean var5 = PermissionsManager.hasPermission(var1, Permission.HOSTEVENT_ANYKIT);
        if (var4.length > 0) {
            if (this.isOnCooldown(var1, var4[0])) {
                return true;
            }
            if (var4[0].equalsIgnoreCase("brackets")) {
                if (PermissionsManager.hasPermission(var1, Permission.HOSTEVENT_BRACKETS)) {
                    if (BracketsCommand.brackets != null) {
                        this.plugin.sendMessage(var1, "brackets-already-started");
                    } else if (var1 instanceof Player && var4.length < 2) {
                        Player var14 = (Player) var1;
                        SimpleKitSelector.openSelector(
                                var14,
                                BattleKitType.BRACKETS,
                                var3x -> {
                                    this.startBrackets(var1, var3x);
                                    var14.chat("/brackets join");
                                });
                    } else {
                        BattleKit var13 =
                                var5 && var4.length > 1 ? BattleKit.getKit(var4[1]) : null;
                        if (var4.length > 1 && var13 == null) {
                            var1.sendMessage(ChatColor.RED + "Invalid kit!");
                            return true;
                        }
                        this.startBrackets(var1, var13);
                        if (var1 instanceof Player) {
                            ((Player) var1).chat("/brackets join");
                        }
                    }
                } else {
                    this.plugin.sendMessage(var1, "no-permission");
                }
                return true;
            }
            if (var4[0].equalsIgnoreCase("sumo")) {
                if (PermissionsManager.hasPermission(var1, Permission.HOSTEVENT_SUMO)) {
                    if (SumoCommand.sumo != null) {
                        this.plugin.sendMessage(var1, "sumo-already-started");
                    } else {
                        PlayerHostEvent var12 = new PlayerHostEvent(var4[0], var1);
                        Bukkit.getPluginManager().callEvent(var12);
                        if (var12.isCancelled()) {
                            return true;
                        }
                        this.plugin.sendMessage(var1, "sumo-starting");
                        AutomaticEvent var16 = new AutomaticEvent(this.plugin, var4[0]);
                        var16.setHoster(var1.getName());
                        var16.setCallback(this.callback(var1, var4[0]));
                        if (var1 instanceof Player) {
                            ((Player) var1).chat("/sumo join");
                        }
                    }
                } else {
                    this.plugin.sendMessage(var1, "no-permission");
                }
                return true;
            }
            if (var4[0].equalsIgnoreCase("koth")) {
                if (PermissionsManager.hasPermission(var1, Permission.HOSTEVENT_KOTH)) {
                    if (!KOTHCommand.open
                            && (KOTHCommand.koth == null || !KOTHCommand.koth.hasStarted())) {
                        PlayerHostEvent var11 = new PlayerHostEvent(var4[0], var1);
                        Bukkit.getPluginManager().callEvent(var11);
                        if (var11.isCancelled()) {
                            return true;
                        }
                        this.plugin.sendMessage(var1, "koth-starting");
                        BattleKit var15 =
                                var5 && var4.length > 1 ? BattleKit.getKit(var4[1]) : null;
                        if (var4.length > 1 && var15 == null) {
                            var1.sendMessage(ChatColor.RED + "Invalid kit!");
                            return true;
                        }
                        AutomaticEvent var17 =
                                new AutomaticEvent(this.plugin, var4[0].toLowerCase(), var15);
                        var17.setHoster(var1.getName());
                        var17.setCallback(this.callback(var1, var4[0]));
                        if (var1 instanceof Player) {
                            ((Player) var1).chat("/koth join");
                        }
                    } else {
                        this.plugin.sendMessage(var1, "koth-already-started");
                    }
                } else {
                    this.plugin.sendMessage(var1, "no-permission");
                }
                return true;
            }
            if (var4[0].equalsIgnoreCase("lms")) {
                if (PermissionsManager.hasPermission(var1, Permission.HOSTEVENT_LMS)) {
                    if (!LMSCommand.open
                            && (LMSCommand.lms == null || !LMSCommand.lms.hasStarted())) {
                        if (var1 instanceof Player && var4.length < 2) {
                            Player var10 = (Player) var1;
                            SimpleKitSelector.openSelector(
                                    var10,
                                    BattleKitType.LMS,
                                    var2x -> this.startLmsEvent(var1, var2x));
                        } else {
                            BattleKit var9 =
                                    var5 && var4.length > 1 ? BattleKit.getKit(var4[1]) : null;
                            if (var4.length > 1 && var9 == null) {
                                var1.sendMessage(ChatColor.RED + "Invalid kit!");
                                return true;
                            }
                            this.startLmsEvent(var1, var9);
                            if (var1 instanceof Player) {
                                ((Player) var1).chat("/lms join");
                            }
                        }
                    } else {
                        this.plugin.sendMessage(var1, "lms-already-started");
                    }
                } else if (var1 instanceof Player) {
                    this.plugin.sendMessage(var1, "no-permission");
                } else {
                    var1.sendMessage("No permissions!");
                }
                return true;
            }
            if (var4[0].equalsIgnoreCase("juggernaut")) {
                if (!PermissionsManager.hasPermission(var1, Permission.HOSTEVENT_JUGGERNAUT)) {
                    this.plugin.sendMessage(var1, "no-permission");
                    return true;
                }
                if (var4.length > 1) {
                    if (JuggernautCommand.open) {
                        this.plugin.sendMessage(var1, "juggernaut-already-started");
                    } else {
                        Player var6 = Bukkit.getPlayer(var4[1]);
                        if (var6 == null && !var4[1].equalsIgnoreCase("-random")) {
                            this.plugin.sendMessage(var1, "not-online");
                        } else {
                            PlayerHostEvent var7 = new PlayerHostEvent(var4[0], var1);
                            Bukkit.getPluginManager().callEvent(var7);
                            if (var7.isCancelled()) {
                                return true;
                            }
                            this.plugin.sendMessage(var1, "juggernaut-starting");
                            AutomaticEvent var8 = new AutomaticEvent(this.plugin, var4[0], var4[1]);
                            var8.setHoster(var1.getName());
                            var8.setCallback(this.callback(var1, var4[0]));
                            if (var1 instanceof Player) {
                                ((Player) var1).chat("/juggernaut join");
                            }
                        }
                    }
                } else {
                    var1.sendMessage(
                            ChatColor.GOLD
                                    + "/hostevent juggernaut <juggernaut player or -random>");
                }
                return true;
            }
        }
        if (var5) {
            var1.sendMessage(ChatColor.GOLD + "/hostevent brackets [kit]");
            var1.sendMessage(ChatColor.GOLD + "/hostevent sumo");
            var1.sendMessage(ChatColor.GOLD + "/hostevent lms [kit]");
            var1.sendMessage(ChatColor.GOLD + "/hostevent koth [kit]");
            var1.sendMessage(
                    ChatColor.GOLD + "/hostevent juggernaut <juggernaut player or -random>");
        } else {
            var1.sendMessage(ChatColor.GOLD + "/hostevent brackets");
            var1.sendMessage(ChatColor.GOLD + "/hostevent sumo");
            var1.sendMessage(ChatColor.GOLD + "/hostevent lms");
            var1.sendMessage(ChatColor.GOLD + "/hostevent koth");
            var1.sendMessage(
                    ChatColor.GOLD + "/hostevent juggernaut <juggernaut player or -random>");
        }
        return true;
    }

    private void startBrackets(CommandSender var1, BattleKit var2) {
        PlayerHostEvent var3 = new PlayerHostEvent("brackets", var1);
        Bukkit.getPluginManager().callEvent(var3);
        if (!var3.isCancelled()) {
            this.plugin.sendMessage(var1, "brackets-starting");
            AutomaticEvent var4 = new AutomaticEvent(this.plugin, "brackets", var2);
            var4.setHoster(var1.getName());
            var4.setCallback(this.callback(var1, "brackets"));
        }
    }

    private void startLmsEvent(CommandSender var1, BattleKit var2) {
        PlayerHostEvent var3 = new PlayerHostEvent("lms", var1);
        Bukkit.getPluginManager().callEvent(var3);
        if (!var3.isCancelled()) {
            this.plugin.sendMessage(var1, "lms-starting");
            AutomaticEvent var4 = new AutomaticEvent(this.plugin, "lms", var2);
            var4.setHoster(var1.getName());
            var4.setCallback(this.callback(var1, "lms"));
            if (var1 instanceof Player) {
                ((Player) var1).chat("/lms join");
            }
        }
    }

    private boolean isOnCooldown(CommandSender var1, String var2) {
        if (var1 instanceof Player
                && !PermissionsManager.hasPermission(var1, Permission.COOLDOWN_BYPASS)) {
            Player var3 = (Player) var1;
            DefaultPlayerStats var4 = DefaultPlayerStats.getStats(var3.getUniqueId());
            if (var4 != null) {
                return var4.isOnCooldown(var2.toLowerCase(), true);
            }
        }
        return false;
    }

    private Callback<Integer> callback(CommandSender var1, String var2) {
        var2 = var2.toLowerCase();
        UUID var3 = var1 instanceof Player ? ((Player) var1).getUniqueId() : null;
        String var4 = var2;
        return var3x -> {
            if (var3x == 1 && var3 != null) {
                Player var4x = Bukkit.getPlayer(var3);
                if (var4x != null) {
                    DefaultPlayerStats var5x = DefaultPlayerStats.getStats(var3);
                    long var6 =
                            this.plugin
                                            .getConfiguration()
                                            .getInt("cooldowns.hostevent." + var4)
                                            .intValue()
                                    * 60L
                                    * 1000L;
                    var5x.putOnCooldown(var4, System.currentTimeMillis() + var6);
                } else {
                    Scheduler.runAsync(
                            () -> {
                                DefaultPlayerStats var3xx =
                                        DefaultPlayerStats.getStats(var3, true, true);
                                long var4xx =
                                        this.plugin
                                                        .getConfiguration()
                                                        .getInt("cooldowns.hostevent." + var4)
                                                        .intValue()
                                                * 60L
                                                * 1000L;
                                var3xx.putOnCooldown(var4, System.currentTimeMillis() + var4xx);
                                var3xx.save();
                            });
                }
            }
        };
    }

    public List<String> onTabComplete(
            CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length == 2 && Arrays.asList("brackets", "koth").contains(var4[1])) {
            List<String> var6 =
                    this.plugin.kits.stream().map(BattleKit::getName).collect(Collectors.toList());
            var6.removeIf(var1x -> !var1x.toLowerCase().contains(var4[1].toLowerCase()));
            var6.sort(new ContainsComparator(var4[1]));
            return var6;
        } else if (var4.length == 1) {
            ArrayList<String> var5 =
                    new ArrayList<>(Arrays.asList("brackets", "sumo", "koth", "juggernaut", "lms"));
            var5.removeIf(var1x -> !var1x.toLowerCase().contains(var4[0].toLowerCase()));
            var5.sort(new ContainsComparator(var4[0]));
            return var5;
        } else {
            return null;
        }
    }
}
