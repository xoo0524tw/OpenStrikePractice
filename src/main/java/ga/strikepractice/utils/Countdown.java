package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.WrappedPlayer;
import ga.strikepractice.misc.LastInteractListener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class Countdown extends BukkitRunnable {

    private static final Map<Fight, Collection<Countdown>> activeCountdowns =
            new ConcurrentHashMap<>();

    private final List<WrappedPlayer> players;

    private final Map<WrappedPlayer, Location> spawnLocations;

    private final StrikePractice plugin;

    private int count;

    private final int initialCount;

    private volatile Fight fight;

    private BukkitTask stickSpawn;

    private final boolean respawn;

    private final Runnable onFinish;

    private volatile boolean finished;

    private volatile boolean cancelled;

    private Countdown(
            StrikePractice var1,
            Fight var2,
            Collection<Player> var3,
            int var4,
            boolean var5,
            boolean var6,
            Runnable var7) {
        this.players =
                var3.stream()
                        .filter(Objects::nonNull)
                        .map(WrappedPlayer::new)
                        .collect(Collectors.toList());
        this.spawnLocations = new ConcurrentHashMap<>(var3.size());
        this.plugin = var1;
        this.count = var4;
        this.initialCount = var4;
        this.fight = var2;
        this.respawn = var6;
        this.onFinish = var7;
        boolean var8 = false;
        for (WrappedPlayer var10 : this.players) {
            Player var11 = var10.getPlayer();
            if (var11 != null && var11.isOnline()) {
                Location var12 = var11.getLocation();
                if (var5) {
                    Location var13 = Teleporter.getLastTeleportingTo(var11);
                    this.spawnLocations.put(var10, var13 == null ? var12.clone() : var13.clone());
                    var11.setWalkSpeed(0.0F);
                }
                var11.setMetadata("StrikePracticeProtected", new FixedMetadataValue(var1, true));
                BattleKit var14 = BattleKit.getCurrentKit(var11);
                if (var14 != null) {
                    if (var14.isNoDeathCountdown()) {
                        this.count = 0;
                    }
                    if (!var8 && !this.startCountdown(var14, var12.getBlock().getLocation())) {
                        var8 = true;
                    }
                }
            }
        }
    }

    private boolean startCountdown(BattleKit var1, Location var2) {
        if (var1.isBedwars() || var1.isBridges() || var1.getName().contains("sky")) {
            Block var3 = var2.clone().add(0.0, 1.0, 1.0).getBlock();
            byte var4 = var3.getData();
            Location var5 = var2.subtract(0.0, 1.0, 0.0);
            if (var3.getType() == Material.STAINED_GLASS
                    && var5.clone().subtract(0.0, 1.0, 0.0).getBlock().getType() == Material.AIR
                    && (var5.getBlock().getType() == Material.AIR
                            || var5.getBlock().getType() == Material.STAINED_GLASS)) {
                var5.getBlock().setType(Material.STAINED_GLASS);
                var5.getBlock().setData(var4);
                Scheduler.runLater(
                        () -> var5.getBlock().setType(Material.AIR),
                        (StrikePractice.getInstance().getConfiguration().getInt("countdown-time")
                                        + 1)
                                * 20L);
                return true;
            }
        }
        return false;
    }

    public void run() {
        if (!this.cancelled) {
            if (!this.players.isEmpty() && (this.fight == null || !this.fight.hasEnded())) {
                if (this.count > 0) {
                    for (WrappedPlayer var2 : this.players) {
                        Player var3 = var2.getPlayer();
                        if (var3 != null && var3.isOnline()) {
                            if (this.fight == null) {
                                this.fight = AbstractFight.getCurrentFight(var3);
                            }
                            if (this.count <= 5 || this.count % 5 == 0) {
                                String var4 =
                                        this.respawn
                                                ? "respawn-countdown-message"
                                                : "countdown-message";
                                Map var5 = MapUtil.mapOf("<seconds>", this.count);
                                this.plugin.sendMessage(var3, var4, var5);
                                String var6 =
                                        this.respawn
                                                ? "respawn-countdown-title"
                                                : "countdown-title";
                                String var7 =
                                        this.respawn
                                                ? "respawn-countdown-subtitle"
                                                : "countdown-subtitle";
                                this.plugin.sendTitle(var3, var6, var7, var5);
                                SoundManager.playSound(
                                        var3,
                                        this.respawn ? "respawn-countdown-tick" : "countdown-tick");
                            }
                        }
                    }
                    this.count--;
                } else if (this.count == 0) {
                    this.finishCountdown();
                } else {
                    this.cancel();
                }
            } else {
                this.cancel();
            }
        }
    }

    public synchronized void cancel() {
        if (!this.cancelled) {
            this.cancelled = true;
            this.unregister();
            try {
                super.cancel();
            } catch (IllegalStateException var2) {
            }
            if (this.stickSpawn != null) {
                this.stickSpawn.cancel();
            }
        }
    }

    private synchronized boolean markFinished() {
        if (this.finished) {
            return false;
        }
        this.finished = true;
        return true;
    }

    private void finishCountdown() {
        if (this.markFinished()) {
            try {
                for (WrappedPlayer var2 : this.players) {
                    Player var3 = var2.getPlayer();
                    if (var3 != null && var3.isOnline()) {
                        if (this.fight == null) {
                            this.fight = AbstractFight.getCurrentFight(var3);
                        }
                        SoundManager.playSound(
                                var3, this.respawn ? "respawn-countdown-go" : "countdown-go");
                        this.plugin.sendMessage(
                                var3, this.respawn ? "respawn-countdown-go" : "countdown-go");
                        this.plugin.sendTitle(
                                var3,
                                this.respawn ? "respawn-countdown-go-title" : "countdown-go-title",
                                this.respawn
                                        ? "respawn-countdown-go-subtitle"
                                        : "countdown-go-subtitle");
                        var3.removeMetadata("StrikePracticeProtected", this.plugin);
                        if (!LastInteractListener.hasInteractedRecently(
                                        var3.getUniqueId(), this.initialCount * 1000L)
                                && this.plugin
                                        .getConfiguration()
                                        .getBoolean("countdown-inventory-update")) {
                            var3.updateInventory();
                        }
                        BattleKit var4 = BattleKit.getCurrentKit(var3);
                        if (var4 != null && var4.isStickSpawn()) {
                            Scheduler.runSync(() -> var3.setWalkSpeed(0.2F));
                            Location var5 = this.spawnLocations.get(var2);
                            if (var5 != null) {
                                Teleporter.teleportDirect(var3, var5.clone());
                            }
                        }
                        if (this.onFinish != null) {
                            Scheduler.runSync(this.onFinish);
                        }
                    }
                }
            } catch (Exception var9) {
                Bukkit.getLogger()
                        .log(
                                Level.WARNING,
                                "Failed to end countdown for " + this.players.size() + " players",
                                var9);
            } finally {
                this.cancel();
            }
        }
    }

    private void unregister() {
        if (this.fight != null) {
            activeCountdowns.computeIfPresent(
                    this.fight,
                    (var1, var2) -> {
                        var2.remove(this);
                        return var2.isEmpty() ? null : var2;
                    });
        }
    }

    private void finishOnMainThread() {
        Scheduler.ensureMainThread(this::finishCountdown);
    }

    public static boolean skipCountdown(Fight var0) {
        if (var0 == null) {
            return false;
        }
        Collection var1 = activeCountdowns.get(var0);
        if (var1 != null && !var1.isEmpty()) {
            boolean var2 = false;
            for (Countdown var6 : (Countdown[]) var1.toArray(new Countdown[0])) {
                if (var6 != null && !var6.respawn) {
                    var6.finishOnMainThread();
                    var2 = true;
                }
            }
            return var2;
        } else {
            return false;
        }
    }

    public static synchronized void startCountdown(Collection<Player> var0, boolean var1) {
        startCountdown(var0, var1, false);
    }

    public static synchronized void startCountdown(
            Collection<Player> var0, boolean var1, boolean var2) {
        String var3 = var2 ? "respawn-countdown-time" : "countdown-time";
        startCountdown(
                var0,
                StrikePractice.getInstance().getConfiguration().getInt(var3),
                var1,
                var2,
                null);
    }

    public static synchronized void startCountdown(
            Collection<Player> var0, boolean var1, boolean var2, Runnable var3) {
        String var4 = var2 ? "respawn-countdown-time" : "countdown-time";
        startCountdown(
                var0,
                StrikePractice.getInstance().getConfiguration().getInt(var4),
                var1,
                var2,
                var3);
    }

    public static void startCountdown(Collection<Player> var0, int var1, boolean var2) {
        startCountdown(var0, var1, var2, false, null);
    }

    public static void startCountdown(
            Collection<Player> var0, int var1, boolean var2, Runnable var3) {
        startCountdown(var0, var1, var2, false, var3);
    }

    public static void startCountdown(
            Collection<Player> var0, int var1, boolean var2, boolean var3, Runnable var4) {
        startCountdown(null, var0, var1, var2, var3, var4);
    }

    public static synchronized void startCountdown(
            Fight var0, Collection<Player> var1, boolean var2) {
        startCountdown(var0, var1, var2, false);
    }

    public static synchronized void startCountdown(
            Fight var0, Collection<Player> var1, boolean var2, boolean var3) {
        String var4 = var3 ? "respawn-countdown-time" : "countdown-time";
        startCountdown(
                var0,
                var1,
                StrikePractice.getInstance().getConfiguration().getInt(var4),
                var2,
                var3,
                null);
    }

    public static synchronized void startCountdown(
            Fight var0, Collection<Player> var1, boolean var2, boolean var3, Runnable var4) {
        String var5 = var3 ? "respawn-countdown-time" : "countdown-time";
        startCountdown(
                var0,
                var1,
                StrikePractice.getInstance().getConfiguration().getInt(var5),
                var2,
                var3,
                var4);
    }

    public static void startCountdown(Fight var0, Collection<Player> var1, int var2, boolean var3) {
        startCountdown(var0, var1, var2, var3, false, null);
    }

    public static void startCountdown(
            Fight var0, Collection<Player> var1, int var2, boolean var3, Runnable var4) {
        startCountdown(var0, var1, var2, var3, false, var4);
    }

    public static void startCountdown(
            Fight var0,
            Collection<Player> var1,
            int var2,
            boolean var3,
            boolean var4,
            Runnable var5) {
        StrikePractice var6 = StrikePractice.getInstance();
        final Countdown var7 = new Countdown(var6, var0, var1, var2, var3, var4, var5);
        if (var0 != null) {
            activeCountdowns.compute(
                    var0,
                    (var1x, var2x) -> {
                        if (var2x == null) {
                            var2x = ConcurrentHashMap.newKeySet();
                        }
                        var2x.add(var7);
                        return var2x;
                    });
        }
        var7.runTaskTimerAsynchronously(var6, 20L, 20L);
        if (var3) {
            var7.stickSpawn =
                    (new BukkitRunnable() {

                                public void run() {
                                    for (WrappedPlayer var2x : var7.players) {
                                        Player var3x = var2x.getPlayer();
                                        if (var3x != null && var3x.isOnline()) {
                                            Fight var4x = AbstractFight.getCurrentFight(var3x);
                                            if (var7.fight == null) {
                                                var7.fight = var4x;
                                            }
                                            if (var7.fight == null || var4x != null) {
                                                Location var5x = var7.spawnLocations.get(var2x);
                                                if (var5x != null) {
                                                    Location var6x = var3x.getLocation();
                                                    var6x.setY(0.0);
                                                    Location var7x = var5x.clone();
                                                    var7x.setY(0.0);
                                                    if (var6x.getWorld() == var7x.getWorld()
                                                            && (var6x.distanceSquared(var7x) > 0.1
                                                                    || var3x.getLocation()
                                                                                    .distanceSquared(
                                                                                            var5x)
                                                                            > 9.0)) {
                                                        Teleporter.teleportDirect(
                                                                var3x, var5x.clone());
                                                    }
                                                } else {
                                                    var7.spawnLocations.put(
                                                            var2x, var3x.getLocation().clone());
                                                }
                                            }
                                        }
                                    }
                                }
                            })
                            .runTaskTimer(var6, 2L, 2L);
        }
    }

    @Deprecated
    public static synchronized void startCountdownByNames(Collection<String> var0, boolean var1) {
        startCountdown(resolvePlayers(var0), var1);
    }

    @Deprecated
    public static synchronized void startCountdownByNames(
            Collection<String> var0, boolean var1, boolean var2) {
        startCountdown(resolvePlayers(var0), var1, var2);
    }

    @Deprecated
    public static void startCountdownByNames(Collection<String> var0, int var1, boolean var2) {
        startCountdown(resolvePlayers(var0), var1, var2);
    }

    private static Collection<Player> resolvePlayers(Collection<String> var0) {
        return var0.stream()
                .map(PlayerUtil::getPlayer)
                .filter(var0x -> var0x != null && var0x.isOnline())
                .collect(Collectors.toList());
    }
}
