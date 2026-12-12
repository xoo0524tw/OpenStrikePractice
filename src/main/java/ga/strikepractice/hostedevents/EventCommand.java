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

    public EventCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean hasPermission = PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_ANYKIT);
        if (args.length > 0) {
            if (this.isOnCooldown(sender, args[0])) {
                return true;
            }
            if (args[0].equalsIgnoreCase("brackets")) {
                if (PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_BRACKETS)) {
                    if (BracketsCommand.brackets != null) {
                        this.plugin.sendMessage(sender, "brackets-already-started");
                    } else if (sender instanceof Player && args.length < 2) {
                        Player player = (Player) sender;
                        SimpleKitSelector.openSelector(player, BattleKitType.BRACKETS, kit -> {
                            this.startBrackets(sender, kit);
                            player.chat("/brackets join");
                        });
                    } else {
                        BattleKit kit = hasPermission && args.length > 1 ? BattleKit.getKit(args[1]) : null;
                        if (args.length > 1 && kit == null) {
                            sender.sendMessage(ChatColor.RED + "Invalid kit!");
                            return true;
                        }
                        this.startBrackets(sender, kit);
                        if (sender instanceof Player) {
                            ((Player) sender).chat("/brackets join");
                        }
                    }
                } else {
                    this.plugin.sendMessage(sender, "no-permission");
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("sumo")) {
                if (PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_SUMO)) {
                    if (SumoCommand.sumo != null) {
                        this.plugin.sendMessage(sender, "sumo-already-started");
                    } else {
                        PlayerHostEvent event = new PlayerHostEvent(args[0], sender);
                        Bukkit.getPluginManager().callEvent(event);
                        if (event.isCancelled()) {
                            return true;
                        }
                        this.plugin.sendMessage(sender, "sumo-starting");
                        AutomaticEvent otherEvent = new AutomaticEvent(this.plugin, args[0]);
                        otherEvent.setHoster(sender.getName());
                        otherEvent.setCallback(this.callback(sender, args[0]));
                        if (sender instanceof Player) {
                            ((Player) sender).chat("/sumo join");
                        }
                    }
                } else {
                    this.plugin.sendMessage(sender, "no-permission");
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("koth")) {
                if (PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_KOTH)) {
                    if (!KOTHCommand.open && (KOTHCommand.koth == null || !KOTHCommand.koth.hasStarted())) {
                        PlayerHostEvent event = new PlayerHostEvent(args[0], sender);
                        Bukkit.getPluginManager().callEvent(event);
                        if (event.isCancelled()) {
                            return true;
                        }
                        this.plugin.sendMessage(sender, "koth-starting");
                        BattleKit kit = hasPermission && args.length > 1 ? BattleKit.getKit(args[1]) : null;
                        if (args.length > 1 && kit == null) {
                            sender.sendMessage(ChatColor.RED + "Invalid kit!");
                            return true;
                        }
                        AutomaticEvent otherEvent = new AutomaticEvent(this.plugin, args[0].toLowerCase(), kit);
                        otherEvent.setHoster(sender.getName());
                        otherEvent.setCallback(this.callback(sender, args[0]));
                        if (sender instanceof Player) {
                            ((Player) sender).chat("/koth join");
                        }
                    } else {
                        this.plugin.sendMessage(sender, "koth-already-started");
                    }
                } else {
                    this.plugin.sendMessage(sender, "no-permission");
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("lms")) {
                if (PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_LMS)) {
                    if (!LMSCommand.open && (LMSCommand.lms == null || !LMSCommand.lms.hasStarted())) {
                        if (sender instanceof Player && args.length < 2) {
                            Player player = (Player) sender;
                            SimpleKitSelector.openSelector(player, BattleKitType.LMS,
                                    kit -> this.startLmsEvent(sender, kit));
                        } else {
                            BattleKit kit = hasPermission && args.length > 1 ? BattleKit.getKit(args[1]) : null;
                            if (args.length > 1 && kit == null) {
                                sender.sendMessage(ChatColor.RED + "Invalid kit!");
                                return true;
                            }
                            this.startLmsEvent(sender, kit);
                            if (sender instanceof Player) {
                                ((Player) sender).chat("/lms join");
                            }
                        }
                    } else {
                        this.plugin.sendMessage(sender, "lms-already-started");
                    }
                } else if (sender instanceof Player) {
                    this.plugin.sendMessage(sender, "no-permission");
                } else {
                    sender.sendMessage("No permissions!");
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("juggernaut")) {
                if (!PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_JUGGERNAUT)) {
                    this.plugin.sendMessage(sender, "no-permission");
                    return true;
                }
                if (args.length > 1) {
                    if (JuggernautCommand.open) {
                        this.plugin.sendMessage(sender, "juggernaut-already-started");
                    } else {
                        Player player = Bukkit.getPlayer(args[1]);
                        if (player == null && !args[1].equalsIgnoreCase("-random")) {
                            this.plugin.sendMessage(sender, "not-online");
                        } else {
                            PlayerHostEvent event = new PlayerHostEvent(args[0], sender);
                            Bukkit.getPluginManager().callEvent(event);
                            if (event.isCancelled()) {
                                return true;
                            }
                            this.plugin.sendMessage(sender, "juggernaut-starting");
                            AutomaticEvent otherEvent = new AutomaticEvent(this.plugin, args[0], args[1]);
                            otherEvent.setHoster(sender.getName());
                            otherEvent.setCallback(this.callback(sender, args[0]));
                            if (sender instanceof Player) {
                                ((Player) sender).chat("/juggernaut join");
                            }
                        }
                    }
                } else {
                    sender.sendMessage(ChatColor.GOLD + "/hostevent juggernaut <juggernaut player or -random>");
                }
                return true;
            }
        }
        if (hasPermission) {
            sender.sendMessage(ChatColor.GOLD + "/hostevent brackets [kit]");
            sender.sendMessage(ChatColor.GOLD + "/hostevent sumo");
            sender.sendMessage(ChatColor.GOLD + "/hostevent lms [kit]");
            sender.sendMessage(ChatColor.GOLD + "/hostevent koth [kit]");
            sender.sendMessage(ChatColor.GOLD + "/hostevent juggernaut <juggernaut player or -random>");
        } else {
            sender.sendMessage(ChatColor.GOLD + "/hostevent brackets");
            sender.sendMessage(ChatColor.GOLD + "/hostevent sumo");
            sender.sendMessage(ChatColor.GOLD + "/hostevent lms");
            sender.sendMessage(ChatColor.GOLD + "/hostevent koth");
            sender.sendMessage(ChatColor.GOLD + "/hostevent juggernaut <juggernaut player or -random>");
        }
        return true;
    }

    private void startBrackets(CommandSender sender, BattleKit kit) {
        PlayerHostEvent event = new PlayerHostEvent("brackets", sender);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        this.plugin.sendMessage(sender, "brackets-starting");
        AutomaticEvent otherEvent = new AutomaticEvent(this.plugin, "brackets", kit);
        otherEvent.setHoster(sender.getName());
        otherEvent.setCallback(this.callback(sender, "brackets"));
    }

    private void startLmsEvent(CommandSender sender, BattleKit kit) {
        PlayerHostEvent event = new PlayerHostEvent("lms", sender);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        this.plugin.sendMessage(sender, "lms-starting");
        AutomaticEvent otherEvent = new AutomaticEvent(this.plugin, "lms", kit);
        otherEvent.setHoster(sender.getName());
        otherEvent.setCallback(this.callback(sender, "lms"));
        if (sender instanceof Player) {
            ((Player) sender).chat("/lms join");
        }
    }

    private boolean isOnCooldown(CommandSender sender, String cooldownKey) {
        if (sender instanceof Player && !PermissionsManager.hasPermission(sender, Permission.COOLDOWN_BYPASS)) {
            Player player = (Player) sender;
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
            if (stats != null) {
                return stats.isOnCooldown(cooldownKey.toLowerCase(), true);
            }
        }
        return false;
    }

    private Callback<Integer> callback(CommandSender sender, String response) {
        response = response.toLowerCase();
        UUID playerId = sender instanceof Player ? ((Player) sender).getUniqueId() : null;
        String eventName = response;
        return choice -> {
            if (choice == 1 && playerId != null) {
                Player player = Bukkit.getPlayer(playerId);
                if (player != null) {
                    DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId);
                    long cooldownsHostevent = this.plugin.getConfiguration()
                            .getInt("cooldowns.hostevent." + eventName).intValue() * 60L * 1000L;
                    stats.putOnCooldown(eventName, System.currentTimeMillis() + cooldownsHostevent);
                } else {
                    Scheduler.runAsync(() -> {
                        DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId, true, true);
                        long cooldownsHostevent = this.plugin.getConfiguration()
                                .getInt("cooldowns.hostevent." + eventName).intValue() * 60L * 1000L;
                        stats.putOnCooldown(eventName, System.currentTimeMillis() + cooldownsHostevent);
                        stats.save();
                    });
                }
            }
        };
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 2 && Arrays.asList("brackets", "koth").contains(args[1])) {
            List<String> lines = this.plugin.kits.stream().map(BattleKit::getName).collect(Collectors.toList());
            lines.removeIf(suggestion -> !suggestion.toLowerCase().contains(args[1].toLowerCase()));
            lines.sort(new ContainsComparator(args[1]));
            return lines;
        }
        if (args.length != 1) {
            return null;
        }

        ArrayList<String> lines = new ArrayList<>(Arrays.asList("brackets", "sumo", "koth", "juggernaut", "lms"));
        lines.removeIf(suggestion -> !suggestion.toLowerCase().contains(args[0].toLowerCase()));
        lines.sort(new ContainsComparator(args[0]));
        return lines;
    }
}
