package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.BedWars;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InstaVoidRunnable extends BukkitRunnable {
    private final StrikePractice plugin;
    private final double instaVoidYLevel;

    private final Map<UUID, Long> lastTriggerTimestamps = new HashMap<>();

    private static final long TRIGGER_COOLDOWN_MS = 2000L;

    public InstaVoidRunnable(StrikePractice plugin, boolean enabled) {
        int interval = 10;
        this.plugin = plugin;
        this.instaVoidYLevel = plugin.getConfiguration().getDouble("insta-void-y-level");
        if (enabled) {
            this.runTaskTimerAsynchronously(plugin, interval, interval);
        } else {
            this.runTaskTimer(plugin, interval, interval);
        }
    }

    public void run() {
        try {
            this.checkPlayers();
        } catch (IllegalStateException ignored) {
            this.cancel();
            new InstaVoidRunnable(this.plugin, false);
        }
    }

    private boolean isWater(Location location) {
        Material type = location.getBlock().getType();
        return type != null && type.toString().contains("WATER");
    }

    private boolean canTrigger(Player player) {
        UUID playerId = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastInteraction = this.lastTriggerTimestamps.get(playerId);
        if (lastInteraction != null && now - lastInteraction < 2000L) {
            return false;
        }
        this.lastTriggerTimestamps.put(playerId, now);
        return true;
    }

    private void checkPlayers() {
        if (StrikePractice.random.nextDouble() < 0.01) {
            this.cleanupTimestamps();
        }
        for (Fight fight : AbstractFight.getFights().values()) {
            if (!fight.hasEnded() && fight.hasStarted() && fight.getKit() != null) {
                checkFight(fight);
            }
        }
    }

    public void cancel() {
        super.cancel();
        this.lastTriggerTimestamps.clear();
    }

    private void cleanupTimestamps() {
        long now = System.currentTimeMillis();
        long expirationMillis = 60000L;
        this.lastTriggerTimestamps.entrySet().removeIf(entry -> now - entry.getValue() > expirationMillis);
    }

    private void checkFight(Fight fight) {
        BattleKit kit = fight.getKit();
        String name = kit.getName();
        boolean isBridges = kit.isBedwars() || kit.isParkour() || kit.isBridges();
        boolean sumo = !isBridges && (name.contains("sumo") || name.contains("spleef"));
        if (!isBridges && !sumo && !kit.isNoDamage()) {
            return;
        }
        boolean isParkour = sumo || kit.isParkour();
        for (Player player : fight.getPlayersInFight()) {
            if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                continue;
            }
            Location location = player.getLocation();
            if (player.isDead()) {
                continue;
            }
            boolean belowVoid = location.getBlockY() < this.instaVoidYLevel;
            boolean inWater = !belowVoid && isParkour && this.isWater(location);
            if ((!belowVoid && !inWater) || !this.canTrigger(player)) {
                continue;
            }
            if (inWater) {
                if (kit.isParkour()) {
                    SPDebugger.debug("Player " + player.getName()
                            + " considered dead due to insta-void in parkour");
                    Location ownSpawn = BedWars.getOwnSpawn(player, fight);
                    Teleporter.teleport(player, ownSpawn);
                    continue;
                }
                if (!sumo) {
                    continue;
                }
            }
            BestOf bestOf = null;
            if (fight instanceof BestOfFight) {
                BestOfFight bestOfFight = (BestOfFight) fight;
                bestOf = bestOfFight.getBestOf();
                if (bestOfFight.isBreakTime()) {
                    break;
                }
            }
            if (bestOf != null && !bestOf.endsNow(player.getUniqueId())) {
                Scheduler.ensureMainThread(() -> {
                    SPDebugger.debug("Player " + player.getName()
                            + " considered dead in best of fight due to insta-void");
                    if (kit.isBedwars()) {
                        BedWars.handleDeathDefault(player);
                    } else if (kit.isBridges()) {
                        BedWars.respawnDefault(player);
                    } else {
                        fight.handleDeath(player);
                    }
                });
            } else {
                Scheduler.ensureMainThread(() -> {
                    SPDebugger.debug("Player " + player.getName() + " considered dead due to insta-void");
                    if (kit.isBedwars()) {
                        BedWars.handleDeathDefault(player);
                    } else if (kit.isBridges()) {
                        BedWars.respawnDefault(player);
                    } else {
                        player.setHealth(0.0);
                    }
                });
            }
        }

    }

}
