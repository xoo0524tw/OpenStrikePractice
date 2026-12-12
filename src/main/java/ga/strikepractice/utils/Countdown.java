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
    private static final Map<Fight, Collection<Countdown>> activeCountdowns = new ConcurrentHashMap<>();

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

    private Countdown(StrikePractice plugin, Fight fight, Collection<Player> players,
            int count, boolean freezePlayers, boolean respawn, Runnable onFinish) {
        this.players = players.stream().filter(Objects::nonNull).map(WrappedPlayer::new)
                .collect(Collectors.toList());
        this.spawnLocations = new ConcurrentHashMap<>(players.size());
        this.plugin = plugin;
        this.count = count;
        this.initialCount = count;
        this.fight = fight;
        this.respawn = respawn;
        this.onFinish = onFinish;
        boolean initialized = false;
        for (WrappedPlayer wrappedPlayer : this.players) {
            Player player = wrappedPlayer.getPlayer();
            if (player != null && player.isOnline()) {
                Location location = player.getLocation();
                if (freezePlayers) {
                    Location lastTeleportingTo = Teleporter.getLastTeleportingTo(player);
                    this.spawnLocations.put(wrappedPlayer,
                            lastTeleportingTo == null ? location.clone() : lastTeleportingTo.clone());
                    player.setWalkSpeed(0.0F);
                }
                player.setMetadata("StrikePracticeProtected", new FixedMetadataValue(plugin, true));
                BattleKit currentKit = BattleKit.getCurrentKit(player);
                if (currentKit != null) {
                    if (currentKit.isNoDeathCountdown()) {
                        this.count = 0;
                    }
                    if (!initialized && !this.startCountdown(currentKit, location.getBlock().getLocation())) {
                        initialized = true;
                    }
                }
            }
        }
    }

    private boolean startCountdown(BattleKit kit, Location location) {
        if (kit.isBedwars() || kit.isBridges() || kit.getName().contains("sky")) {
            Block block = location.clone().add(0.0, 1.0, 1.0).getBlock();
            byte data = block.getData();
            Location targetLocation = location.subtract(0.0, 1.0, 0.0);
            if (block.getType() == Material.STAINED_GLASS
                    && targetLocation.clone().subtract(0.0, 1.0, 0.0).getBlock().getType() == Material.AIR
                    && (targetLocation.getBlock().getType() == Material.AIR
                    || targetLocation.getBlock().getType() == Material.STAINED_GLASS)) {
                targetLocation.getBlock().setType(Material.STAINED_GLASS);
                targetLocation.getBlock().setData(data);
                Scheduler.runLater(() -> targetLocation.getBlock().setType(Material.AIR),
                        (StrikePractice.getInstance().getConfiguration().getInt("countdown-time") + 1) * 20L);
                return true;
            }
        }
        return false;
    }

    public void run() {
        if (this.cancelled) {
            return;
        }

        if (!this.players.isEmpty() && (this.fight == null || !this.fight.hasEnded())) {
            if (this.count > 0) {
                for (WrappedPlayer wrappedPlayer : this.players) {
                    Player player = wrappedPlayer.getPlayer();
                    if (player != null && player.isOnline()) {
                        if (this.fight == null) {
                            this.fight = AbstractFight.getCurrentFight(player);
                        }
                        if (this.count <= 5 || this.count % 5 == 0) {
                            String message = this.respawn ? "respawn-countdown-message" : "countdown-message";
                            Map<String, Object> replacements = MapUtil.mapOf("<seconds>", this.count);
                            this.plugin.sendMessage(player, message, replacements);
                            String messageKey = this.respawn ? "respawn-countdown-title" : "countdown-title";
                            String titleKey = this.respawn ? "respawn-countdown-subtitle" : "countdown-subtitle";
                            this.plugin.sendTitle(player, messageKey, titleKey, replacements);
                            SoundManager.playSound(player,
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

    public synchronized void cancel() {
        if (this.cancelled) {
            return;
        }

        this.cancelled = true;
        this.unregister();
        try {
            super.cancel();
        } catch (IllegalStateException ignored) {
        }
        if (this.stickSpawn != null) {
            this.stickSpawn.cancel();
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
        if (!this.markFinished()) {
            return;
        }

        try {
            for (WrappedPlayer wrappedPlayer : this.players) {
                Player player = wrappedPlayer.getPlayer();
                if (player != null && player.isOnline()) {
                    if (this.fight == null) {
                        this.fight = AbstractFight.getCurrentFight(player);
                    }
                    SoundManager.playSound(player, this.respawn ? "respawn-countdown-go" : "countdown-go");
                    this.plugin.sendMessage(player, this.respawn ? "respawn-countdown-go" : "countdown-go");
                    this.plugin.sendTitle(player,
                            this.respawn ? "respawn-countdown-go-title" : "countdown-go-title",
                            this.respawn ? "respawn-countdown-go-subtitle" : "countdown-go-subtitle");
                    player.removeMetadata("StrikePracticeProtected", this.plugin);
                    if (!LastInteractListener.hasInteractedRecently(player.getUniqueId(), this.initialCount * 1000L)
                            && this.plugin.getConfiguration().getBoolean("countdown-inventory-update")) {
                        player.updateInventory();
                    }
                    BattleKit currentKit = BattleKit.getCurrentKit(player);
                    if (currentKit != null && currentKit.isStickSpawn()) {
                        Scheduler.runSync(() -> player.setWalkSpeed(0.2F));
                        Location location = this.spawnLocations.get(wrappedPlayer);
                        if (location != null) {
                            Teleporter.teleportDirect(player, location.clone());
                        }
                    }
                    if (this.onFinish != null) {
                        Scheduler.runSync(this.onFinish);
                    }
                }
            }
        } catch (Exception failure) {
            Bukkit.getLogger().log(Level.WARNING,
                    "Failed to end countdown for " + this.players.size() + " players", failure);
        } finally {
            this.cancel();
        }
    }

    private void unregister() {
        if (this.fight == null) {
            return;
        }

        activeCountdowns.computeIfPresent(this.fight, (fight, countdowns) -> {
            countdowns.remove(this);
            return countdowns.isEmpty() ? null : countdowns;
        });
    }

    private void finishOnMainThread() {
        Scheduler.ensureMainThread(this::finishCountdown);
    }

    public static boolean skipCountdown(Fight fight) {
        if (fight == null) {
            return false;
        }
        Collection<Countdown> fightCountdowns = activeCountdowns.get(fight);
        if (!(fightCountdowns != null && !fightCountdowns.isEmpty())) {
            return false;
        }

        boolean skipped = false;
        for (Countdown countdown : fightCountdowns.toArray(new Countdown[0])) {
            if (countdown != null && !countdown.respawn) {
                countdown.finishOnMainThread();
                skipped = true;
            }
        }
        return skipped;
    }

    public static synchronized void startCountdown(Collection<Player> players, boolean freezePlayers) {
        startCountdown(players, freezePlayers, false);
    }

    public static synchronized void startCountdown(
            Collection<Player> players, boolean freezePlayers, boolean respawn) {
        String countdownKey = respawn ? "respawn-countdown-time" : "countdown-time";
        startCountdown(players, StrikePractice.getInstance().getConfiguration().getInt(countdownKey),
                freezePlayers, respawn, null);
    }

    public static synchronized void startCountdown(
            Collection<Player> players, boolean freezePlayers, boolean respawn, Runnable onFinish) {
        String countdownKey = respawn ? "respawn-countdown-time" : "countdown-time";
        startCountdown(players, StrikePractice.getInstance().getConfiguration().getInt(countdownKey),
                freezePlayers, respawn, onFinish);
    }

    public static void startCountdown(Collection<Player> players, int seconds, boolean freezePlayers) {
        startCountdown(players, seconds, freezePlayers, false, null);
    }

    public static void startCountdown(
            Collection<Player> players, int seconds, boolean freezePlayers, Runnable onFinish) {
        startCountdown(players, seconds, freezePlayers, false, onFinish);
    }

    public static void startCountdown(Collection<Player> players, int seconds,
            boolean freezePlayers, boolean respawn, Runnable onFinish) {
        startCountdown(null, players, seconds, freezePlayers, respawn, onFinish);
    }

    public static synchronized void startCountdown(Fight fight, Collection<Player> players, boolean freezePlayers) {
        startCountdown(fight, players, freezePlayers, false);
    }

    public static synchronized void startCountdown(
            Fight fight, Collection<Player> players, boolean freezePlayers, boolean respawn) {
        String countdownKey = respawn ? "respawn-countdown-time" : "countdown-time";
        startCountdown(fight, players, StrikePractice.getInstance().getConfiguration().getInt(countdownKey),
                freezePlayers, respawn, null);
    }

    public static synchronized void startCountdown(Fight fight, Collection<Player> players,
            boolean freezePlayers, boolean respawn, Runnable onFinish) {
        String countdownKey = respawn ? "respawn-countdown-time" : "countdown-time";
        startCountdown(fight, players, StrikePractice.getInstance().getConfiguration().getInt(countdownKey),
                freezePlayers, respawn, onFinish);
    }

    public static void startCountdown(Fight fight, Collection<Player> players, int seconds, boolean freezePlayers) {
        startCountdown(fight, players, seconds, freezePlayers, false, null);
    }

    public static void startCountdown(Fight fight, Collection<Player> players,
            int seconds, boolean freezePlayers, Runnable onFinish) {
        startCountdown(fight, players, seconds, freezePlayers, false, onFinish);
    }

    public static void startCountdown(Fight fight, Collection<Player> players,
            int seconds, boolean freezePlayers, boolean respawn, Runnable onFinish) {
        StrikePractice plugin = StrikePractice.getInstance();
        final Countdown countdown =
                new Countdown(plugin, fight, players, seconds, freezePlayers, respawn, onFinish);
        if (fight != null) {
            activeCountdowns.compute(fight, (candidateFight, countdowns) -> {
                if (countdowns == null) {
                    countdowns = ConcurrentHashMap.newKeySet();
                }
                countdowns.add(countdown);
                return countdowns;
            });
        }
        countdown.runTaskTimerAsynchronously(plugin, 20L, 20L);
        if (!freezePlayers) {
            return;
        }

        countdown.stickSpawn = (new BukkitRunnable() {
            public void run() {
                for (WrappedPlayer wrappedPlayer : countdown.players) {
                    Player player = wrappedPlayer.getPlayer();
                    if (player != null && player.isOnline()) {
                        Fight fight = AbstractFight.getCurrentFight(player);
                        if (countdown.fight == null) {
                            countdown.fight = fight;
                        }
                        if (countdown.fight == null || fight != null) {
                            Location location = countdown.spawnLocations.get(wrappedPlayer);
                            if (location != null) {
                                Location targetLocation = player.getLocation();
                                targetLocation.setY(0.0);
                                Location otherLocation = location.clone();
                                otherLocation.setY(0.0);
                                if (targetLocation.getWorld() == otherLocation.getWorld()
                                        && (targetLocation.distanceSquared(otherLocation) > 0.1
                                        || player.getLocation().distanceSquared(location) > 9.0)) {
                                    Teleporter.teleportDirect(player, location.clone());
                                }
                            } else {
                                countdown.spawnLocations.put(wrappedPlayer, player.getLocation().clone());
                            }
                        }
                    }
                }
            }
        }).runTaskTimer(plugin, 2L, 2L);
    }

    @Deprecated
    public static synchronized void startCountdownByNames(Collection<String> playerNames, boolean freezePlayers) {
        startCountdown(resolvePlayers(playerNames), freezePlayers);
    }

    @Deprecated
    public static synchronized void startCountdownByNames(
            Collection<String> playerNames, boolean freezePlayers, boolean respawn) {
        startCountdown(resolvePlayers(playerNames), freezePlayers, respawn);
    }

    @Deprecated
    public static void startCountdownByNames(Collection<String> playerNames, int seconds, boolean freezePlayers) {
        startCountdown(resolvePlayers(playerNames), seconds, freezePlayers);
    }

    private static Collection<Player> resolvePlayers(Collection<String> playerNames) {
        return playerNames.stream().map(PlayerUtil::getPlayer)
                .filter(player -> player != null && player.isOnline()).collect(Collectors.toList());
    }
}
