package ga.strikepractice.fights.other;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.delayedteleport.DelayedTeleport;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SimpleKitSelector;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class FFAManager implements CommandExecutor, Listener {
    private final StrikePractice plugin;
    private boolean noFallDamage;

    private final Map<Arena, FFAFight> ffaFights = new ConcurrentHashMap<>();

    private long lastResetTime;
    private final long resetDelayTicks;
    public final boolean useCopiedArenas;

    public FFAManager(StrikePractice plugin) {
        this.plugin = plugin;
        this.useCopiedArenas = plugin.getConfiguration().getInt("autostack-arenas-on-enable") > 0
                && plugin.getConfiguration().getBoolean("use-copied-arena-for-ffa");
        this.resetDelayTicks = plugin.getConfiguration().getLong("ffa-reset-delay") * 20L * 60L;
        new FFAManager.ArenaResetTask().runTaskTimer(plugin, this.resetDelayTicks, this.resetDelayTicks);
        this.lastResetTime = System.currentTimeMillis() + 30000L;
        Scheduler.runLater(this::registerSpawnFallbackCommand, 100L);
        for (Arena arena : plugin.getArenasManager().getArenas()) {
            if (this.isValidFFAArena(arena)) {
                if (!arena.getKits().isEmpty()) {
                    FFAFight ffaFight = new FFAFight(plugin);
                    ffaFight.setArena(arena);
                    ffaFight.setKit(BattleKit.getKit(arena.getKits().get(0)));
                    if (ffaFight.getKit() != null) {
                        ffaFight.start();
                        arena.setCurrentFight(ffaFight);
                        arena.setCustomMaxChangesPerTick(Math.max(DefaultArena.maxBlockChangesPerTick * 5, 100));
                        this.ffaFights.put(arena, ffaFight);
                        continue;
                    }
                }
                plugin.getLogger().warning("Could not start FFA fight because the kit is not valid. Arena: "
                        + arena.getName());
            }
        }
    }

    public boolean isValidFFAArena(Arena arena) {
        Location center = arena.getCenter();
        if (center == null) {
            SPDebugger.debug("FFA arena " + arena.getName() + " has no center set -> will not be used for FFA.");
            return false;
        }
        if (this.useCopiedArenas) {
            SPDebugger.debug("Using stacked arenas for FFA, arena must be in /sprac arenasworld");
            for (Arena currentArena : this.ffaFights.keySet()) {
                if (currentArena.getOriginalName().equals(arena.getOriginalName())) {
                    SPDebugger.debug("FFA arena " + arena.getName()
                            + " is the base arena (not copied) -> will not be used for FFA.");
                    return false;
                }
            }
        }
        return arena.isFFA() && this.useCopiedArenas == arena.getName().contains(":");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getCause() != null && event.getCause() == DamageCause.FALL && this.noFallDamage)) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(event.getEntity().getUniqueId());
        if (fight instanceof FFAFight && fight.getArena().isBuild()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight instanceof FFAFight && event.getMessage().equalsIgnoreCase("/spawn")) {
            new DelayedTeleport(this.plugin, this.plugin.getConfiguration().getInt("wait-before-leaving-ffa-arena"),
                    player, this.plugin.practiceUtils.getLobby(), () -> {
                AbstractFight.setCurrentFight(player, null);
                this.plugin.clear(player, true, true);
            });
            event.setCancelled(true);
        } else {
            for (Entry entry : this.ffaFights.entrySet()) {
                String lowerCase = event.getMessage().toLowerCase();
                String arenaCommand = "/" + ((Arena) entry.getKey()).getOriginalName().toLowerCase();
                if (lowerCase.startsWith(arenaCommand)) {
                    if (!PvPEvent.isInEvent(player) && !AbstractFight.isInFight(player)
                            && Party.getParty(player) == null && !KitEditorManager.isEditing(player)) {
                        Arena key = (Arena) entry.getKey();
                        String[] parts = lowerCase.split("\\s+");
                        if (parts.length >= 2) {
                            BattleKit kit = BattleKit.getKit(parts[1]);
                            if (kit != null && key.getKits().contains(kit.getName())) {
                                ((FFAFight) entry.getValue()).joinPlayer(player, kit);
                            } else {
                                this.plugin.sendMessage(player, "invalid-kit");
                            }
                        } else if (key.getKits().size() > 1) {
                            this.sendJoinMessage(player, key.getKits(), (FFAFight) entry.getValue());
                        } else {
                            ((FFAFight) entry.getValue())
                                    .joinPlayer(player, ((FFAFight) entry.getValue()).getKit());
                        }
                    } else {
                        this.plugin.sendMessage(player, "can-not-do-command");
                    }
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    public long nextReset() {
        long elapsedMillis = System.currentTimeMillis() - this.lastResetTime;
        return this.resetDelayTicks * 50L - elapsedMillis;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player) sender;
        for (Entry entry : this.ffaFights.entrySet()) {
            if (args.length == 0 || args[0].equalsIgnoreCase(((Arena) entry.getKey()).getOriginalName())) {
                if (!PvPEvent.isInEvent(player) && !AbstractFight.isInFight(player)
                        && Party.getParty(player) == null && !KitEditorManager.isEditing(player)) {
                    Arena key = (Arena) entry.getKey();
                    if (args.length >= 2) {
                        BattleKit kit = BattleKit.getKit(args[1]);
                        if (kit != null && key.getKits().contains(kit.getName())) {
                            ((FFAFight) entry.getValue()).joinPlayer(player, kit);
                        } else {
                            this.plugin.sendMessage(player, "invalid-kit");
                        }
                    } else if (key.getKits().size() > 1) {
                        this.sendJoinMessage(player, key.getKits(), (FFAFight) entry.getValue());
                    } else {
                        ((FFAFight) entry.getValue()).joinPlayer(player, ((FFAFight) entry.getValue()).getKit());
                    }
                } else {
                    this.plugin.sendMessage(player, "can-not-do-command");
                }
                return true;
            }
        }
        return true;
    }

    private void registerSpawnFallbackCommand() {
        SPDebugger.debug("#registerSpawnFallbackCommand");
        if (Bukkit.getPluginCommand("spawn") != null) {
            return;
        }

        SimpleCommandMap simpleCommandMap = this.getCommandMap();
        if (simpleCommandMap != null && simpleCommandMap.getCommand("spawn") == null) {
            try {
                Constructor constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
                constructor.setAccessible(true);
                PluginCommand command = (PluginCommand) constructor.newInstance("spawn", this.plugin);
                command.setDescription("Teleport to spawn or leave an FFA fight.");
                command.setExecutor((sender, candidateCommand, ignoredLabel, parts) -> {
                    this.plugin.getLogger().log(Level.INFO, "StrikePractice /spawn executed but not in FFA");
                    return true;
                });
                command.setTabCompleter((sender, candidateCommand, ignoredArgs, parts) -> null);
                simpleCommandMap.register(this.plugin.getDescription().getName().toLowerCase(Locale.ENGLISH),
                        command);
            } catch (Exception failure) {
                this.plugin.getLogger().log(Level.WARNING, "Failed to register fallback /spawn command", failure);
            }
        } else {
            SPDebugger.debug("spawn command found -> not registering fake command");
        }
    }

    private SimpleCommandMap getCommandMap() {
        try {
            Method method = Bukkit.getServer().getClass().getMethod("getCommandMap");
            return (SimpleCommandMap) method.invoke(Bukkit.getServer());
        } catch (Exception failure) {
            this.plugin.getLogger().log(Level.WARNING, "Failed to access command map for /spawn fallback", failure);
            return null;
        }
    }

    public void onDisable() {
        for (Entry entry : this.ffaFights.entrySet()) {
            Arena key = (Arena) entry.getKey();
            if (key.isBuild()) {
                ((FFAFight) entry.getValue()).setEnded(true);
                key.quickRollback();
            }
        }
    }

    private void sendJoinMessage(Player player, List<String> kitNames, FFAFight ffaFight) {
        SimpleKitSelector.openSelector(player, null, kit -> ffaFight.joinPlayer(player, kit),
                candidateKit -> kitNames.contains(candidateKit.getName()));
    }

    public Map<Arena, FFAFight> getArenaFights() {
        return this.ffaFights;
    }

    private class ArenaResetTask extends BukkitRunnable {
        private BukkitTask task;

        private ArenaResetTask() {}

        public void run() {
            this.task = (new BukkitRunnable() {
                int counter = 30;

                public void run() {
                    if (this.counter > 0 && (this.counter % 10 == 0 || this.counter <= 5)) {
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            Fight fight = AbstractFight.getCurrentFight(onlinePlayer);
                            if (fight instanceof FFAFight && fight.getArena().isBuild()) {
                                FFAManager.this.plugin.sendMessage(onlinePlayer,
                                        "ffa-arena-reset", MapUtil.mapOf("<time>", this.counter + ""));
                            }
                        }
                    } else if (this.counter == 0) {
                        FFAManager.this.noFallDamage = true;
                        for (Entry entry : FFAManager.this.ffaFights.entrySet()) {
                            Arena key = (Arena) entry.getKey();
                            if (key.isBuild()) {
                                resetArena(key, (FFAFight) entry.getValue());
                            }
                        }
                    }
                    if (this.counter < -60) {
                        FFAManager.this.noFallDamage = false;
                        ArenaResetTask.this.task.cancel();
                    }
                    this.counter--;
                }
            }).runTaskTimer(FFAManager.this.plugin, 20L, 20L);
        }
    }

    private void resetArena(Arena key, FFAFight entryValue) {
        HashMap<UUID, Location> positions = new HashMap<>();
        for (UUID playerId : entryValue.getPlayers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && player.isOnline()) {
                positions.put(playerId, player.getLocation().clone());
            }
        }
        key.rollbackArena(entryValue);
        this.lastResetTime = System.currentTimeMillis();
        Scheduler.runLater(() -> movePlayersAfterReset(key, entryValue, positions), 40L);
    }

    private void movePlayersAfterReset(Arena key, FFAFight entryValue, Map<UUID, Location> positions) {
        for (UUID playerId : entryValue.getPlayers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && player.isOnline()) {
                Location location = positions.get(playerId);
                Location targetLocation = player.getLocation();
                if (location != null && (location.distanceSquared(targetLocation) < 0.2
                        || player.getLocation().getBlock().getType() != Material.AIR)) {
                    Location otherLocation = targetLocation.clone().add(0.0, 2.0, 0.0);
                    if (otherLocation.getBlock().getType() != Material.AIR) {
                        otherLocation = key.getCenter().clone().add(0.0, 2.0, 0.0);
                    }
                    player.teleport(otherLocation);
                }
            }
        }

    }

}
