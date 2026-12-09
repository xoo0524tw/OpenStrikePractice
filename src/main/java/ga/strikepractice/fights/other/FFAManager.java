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

    public FFAManager(StrikePractice var1) {
        this.plugin = var1;
        this.useCopiedArenas =
                var1.getConfiguration().getInt("autostack-arenas-on-enable") > 0
                        && var1.getConfiguration().getBoolean("use-copied-arena-for-ffa");
        this.resetDelayTicks = var1.getConfiguration().getLong("ffa-reset-delay") * 20L * 60L;
        new FFAManager.ArenaResetTask()
                .runTaskTimer(var1, this.resetDelayTicks, this.resetDelayTicks);
        this.lastResetTime = System.currentTimeMillis() + 30000L;
        Scheduler.runLater(this::registerSpawnFallbackCommand, 100L);
        for (Arena var3 : var1.getArenasManager().getArenas()) {
            if (this.isValidFFAArena(var3)) {
                if (!var3.getKits().isEmpty()) {
                    FFAFight var4 = new FFAFight(var1);
                    var4.setArena(var3);
                    var4.setKit(BattleKit.getKit(var3.getKits().get(0)));
                    if (var4.getKit() != null) {
                        var4.start();
                        var3.setCurrentFight(var4);
                        var3.setCustomMaxChangesPerTick(
                                Math.max(DefaultArena.maxBlockChangesPerTick * 5, 100));
                        this.ffaFights.put(var3, var4);
                        continue;
                    }
                }
                var1.getLogger()
                        .warning(
                                "Could not start FFA fight because the kit is not valid. Arena: "
                                        + var3.getName());
            }
        }
    }

    public boolean isValidFFAArena(Arena var1) {
        Location var2 = var1.getCenter();
        if (var2 == null) {
            SPDebugger.debug(
                    "FFA arena "
                            + var1.getName()
                            + " has no center set -> will not be used for FFA.");
            return false;
        }
        if (this.useCopiedArenas) {
            SPDebugger.debug("Using stacked arenas for FFA, arena must be in /sprac arenasworld");
            for (Arena var4 : this.ffaFights.keySet()) {
                if (var4.getOriginalName().equals(var1.getOriginalName())) {
                    SPDebugger.debug(
                            "FFA arena "
                                    + var1.getName()
                                    + " is the base arena (not copied) -> will not be used for FFA.");
                    return false;
                }
            }
        }
        return var1.isFFA() && this.useCopiedArenas == var1.getName().contains(":");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent var1) {
        if (var1.getCause() != null && var1.getCause() == DamageCause.FALL && this.noFallDamage) {
            Fight var2 = AbstractFight.getCurrentFight(var1.getEntity().getUniqueId());
            if (var2 instanceof FFAFight && var2.getArena().isBuild()) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent var1) {
        Player var2 = var1.getPlayer();
        Fight var3 = AbstractFight.getCurrentFight(var2);
        if (var3 instanceof FFAFight && var1.getMessage().equalsIgnoreCase("/spawn")) {
            new DelayedTeleport(
                    this.plugin,
                    this.plugin.getConfiguration().getInt("wait-before-leaving-ffa-arena"),
                    var2,
                    this.plugin.practiceUtils.getLobby(),
                    () -> {
                        AbstractFight.setCurrentFight(var2, null);
                        this.plugin.clear(var2, true, true);
                    });
            var1.setCancelled(true);
        } else {
            for (Entry var5 : this.ffaFights.entrySet()) {
                String var6 = var1.getMessage().toLowerCase();
                String var7 = "/" + ((Arena) var5.getKey()).getOriginalName().toLowerCase();
                if (var6.startsWith(var7)) {
                    if (!PvPEvent.isInEvent(var2)
                            && !AbstractFight.isInFight(var2)
                            && Party.getParty(var2) == null
                            && !KitEditorManager.isEditing(var2)) {
                        Arena var8 = (Arena) var5.getKey();
                        String[] var9 = var6.split("\\s+");
                        if (var9.length >= 2) {
                            BattleKit var10 = BattleKit.getKit(var9[1]);
                            if (var10 != null && var8.getKits().contains(var10.getName())) {
                                ((FFAFight) var5.getValue()).joinPlayer(var2, var10);
                            } else {
                                this.plugin.sendMessage(var2, "invalid-kit");
                            }
                        } else if (var8.getKits().size() > 1) {
                            this.sendJoinMessage(var2, var8.getKits(), (FFAFight) var5.getValue());
                        } else {
                            ((FFAFight) var5.getValue())
                                    .joinPlayer(var2, ((FFAFight) var5.getValue()).getKit());
                        }
                    } else {
                        this.plugin.sendMessage(var2, "can-not-do-command");
                    }
                    var1.setCancelled(true);
                    return;
                }
            }
        }
    }

    public long nextReset() {
        long var1 = System.currentTimeMillis() - this.lastResetTime;
        return this.resetDelayTicks * 50L - var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (!(var1 instanceof Player)) {
            return true;
        }
        Player var5 = (Player) var1;
        for (Entry var7 : this.ffaFights.entrySet()) {
            if (var4.length == 0
                    || var4[0].equalsIgnoreCase(((Arena) var7.getKey()).getOriginalName())) {
                if (!PvPEvent.isInEvent(var5)
                        && !AbstractFight.isInFight(var5)
                        && Party.getParty(var5) == null
                        && !KitEditorManager.isEditing(var5)) {
                    Arena var8 = (Arena) var7.getKey();
                    if (var4.length >= 2) {
                        BattleKit var9 = BattleKit.getKit(var4[1]);
                        if (var9 != null && var8.getKits().contains(var9.getName())) {
                            ((FFAFight) var7.getValue()).joinPlayer(var5, var9);
                        } else {
                            this.plugin.sendMessage(var5, "invalid-kit");
                        }
                    } else if (var8.getKits().size() > 1) {
                        this.sendJoinMessage(var5, var8.getKits(), (FFAFight) var7.getValue());
                    } else {
                        ((FFAFight) var7.getValue())
                                .joinPlayer(var5, ((FFAFight) var7.getValue()).getKit());
                    }
                } else {
                    this.plugin.sendMessage(var5, "can-not-do-command");
                }
                return true;
            }
        }
        return true;
    }

    private void registerSpawnFallbackCommand() {
        SPDebugger.debug("#registerSpawnFallbackCommand");
        if (Bukkit.getPluginCommand("spawn") == null) {
            SimpleCommandMap var1 = this.getCommandMap();
            if (var1 != null && var1.getCommand("spawn") == null) {
                try {
                    Constructor var2 =
                            PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
                    var2.setAccessible(true);
                    PluginCommand var3 = (PluginCommand) var2.newInstance("spawn", this.plugin);
                    var3.setDescription("Teleport to spawn or leave an FFA fight.");
                    var3.setExecutor(
                            (var1x, var2x, var3x, var4x) -> {
                                this.plugin
                                        .getLogger()
                                        .log(
                                                Level.INFO,
                                                "StrikePractice /spawn executed but not in FFA");
                                return true;
                            });
                    var3.setTabCompleter((var0, var1x, var2x, var3x) -> null);
                    var1.register(
                            this.plugin.getDescription().getName().toLowerCase(Locale.ENGLISH),
                            var3);
                } catch (Exception var4) {
                    this.plugin
                            .getLogger()
                            .log(Level.WARNING, "Failed to register fallback /spawn command", var4);
                }
            } else {
                SPDebugger.debug("spawn command found -> not registering fake command");
            }
        }
    }

    private SimpleCommandMap getCommandMap() {
        try {
            Method var1 = Bukkit.getServer().getClass().getMethod("getCommandMap");
            return (SimpleCommandMap) var1.invoke(Bukkit.getServer());
        } catch (Exception var2) {
            this.plugin
                    .getLogger()
                    .log(Level.WARNING, "Failed to access command map for /spawn fallback", var2);
            return null;
        }
    }

    public void onDisable() {
        for (Entry var2 : this.ffaFights.entrySet()) {
            Arena var3 = (Arena) var2.getKey();
            if (var3.isBuild()) {
                ((FFAFight) var2.getValue()).setEnded(true);
                var3.quickRollback();
            }
        }
    }

    private void sendJoinMessage(Player var1, List<String> var2, FFAFight var3) {
        SimpleKitSelector.openSelector(
                var1,
                null,
                var2x -> var3.joinPlayer(var1, var2x),
                var1x -> var2.contains(var1x.getName()));
    }

    public Map<Arena, FFAFight> getArenaFights() {
        return this.ffaFights;
    }

    private class ArenaResetTask extends BukkitRunnable {

        private BukkitTask task;

        private ArenaResetTask() {}

        public void run() {
            this.task =
                    (new BukkitRunnable() {

                                int counter = 30;

                                public void run() {
                                    if (this.counter > 0
                                            && (this.counter % 10 == 0 || this.counter <= 5)) {
                                        for (Player var10 : Bukkit.getOnlinePlayers()) {
                                            Fight var11 = AbstractFight.getCurrentFight(var10);
                                            if (var11 instanceof FFAFight
                                                    && var11.getArena().isBuild()) {
                                                FFAManager.this.plugin.sendMessage(
                                                        var10,
                                                        "ffa-arena-reset",
                                                        MapUtil.mapOf("<time>", this.counter + ""));
                                            }
                                        }
                                    } else if (this.counter == 0) {
                                        FFAManager.this.noFallDamage = true;
                                        for (Entry var2 : FFAManager.this.ffaFights.entrySet()) {
                                            Arena var3 = (Arena) var2.getKey();
                                            if (var3.isBuild()) {
                                                FFAFight var4 = (FFAFight) var2.getValue();
                                                HashMap var5 = new HashMap();
                                                for (UUID var7 : var4.getPlayers()) {
                                                    Player var8 = Bukkit.getPlayer(var7);
                                                    if (var8 != null && var8.isOnline()) {
                                                        var5.put(var7, var8.getLocation().clone());
                                                    }
                                                }
                                                var3.rollbackArena(var4);
                                                FFAManager.this.lastResetTime =
                                                        System.currentTimeMillis();
                                                Scheduler.runLater(
                                                        () -> {
                                                            for (UUID var4x : var4.getPlayers()) {
                                                                Player var5x =
                                                                        Bukkit.getPlayer(var4x);
                                                                if (var5x != null
                                                                        && var5x.isOnline()) {
                                                                    Location var6 =
                                                                            (Location)
                                                                                    var5.get(var4x);
                                                                    Location var7x =
                                                                            var5x.getLocation();
                                                                    if (var6 != null
                                                                            && (var6
                                                                                                    .distanceSquared(
                                                                                                            var7x)
                                                                                            < 0.2
                                                                                    || var5x.getLocation()
                                                                                                    .getBlock()
                                                                                                    .getType()
                                                                                            != Material
                                                                                                    .AIR)) {
                                                                        Location var8x =
                                                                                var7x.clone()
                                                                                        .add(
                                                                                                0.0,
                                                                                                2.0,
                                                                                                0.0);
                                                                        if (var8x.getBlock()
                                                                                        .getType()
                                                                                != Material.AIR) {
                                                                            var8x =
                                                                                    var3.getCenter()
                                                                                            .clone()
                                                                                            .add(
                                                                                                    0.0,
                                                                                                    2.0,
                                                                                                    0.0);
                                                                        }
                                                                        var5x.teleport(var8x);
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        40L);
                                            }
                                        }
                                    }
                                    if (this.counter < -60) {
                                        FFAManager.this.noFallDamage = false;
                                        ArenaResetTask.this.task.cancel();
                                    }
                                    this.counter--;
                                }
                            })
                            .runTaskTimer(FFAManager.this.plugin, 20L, 20L);
        }
    }
}
