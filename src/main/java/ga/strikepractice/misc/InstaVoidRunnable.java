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

    public InstaVoidRunnable(StrikePractice var1, boolean var2) {
        int var3 = 10;
        this.plugin = var1;
        this.instaVoidYLevel = var1.getConfiguration().getDouble("insta-void-y-level");
        if (var2) {
            this.runTaskTimerAsynchronously(var1, var3, var3);
        } else {
            this.runTaskTimer(var1, var3, var3);
        }
    }

    public void run() {
        try {
            this.checkPlayers();
        } catch (IllegalStateException var2) {
            this.cancel();
            new InstaVoidRunnable(this.plugin, false);
        }
    }

    private boolean isWater(Location var1) {
        Material var2 = var1.getBlock().getType();
        return var2 != null && var2.toString().contains("WATER");
    }

    private boolean canTrigger(Player var1) {
        UUID var2 = var1.getUniqueId();
        long var3 = System.currentTimeMillis();
        Long var5 = this.lastTriggerTimestamps.get(var2);
        if (var5 != null && var3 - var5 < 2000L) {
            return false;
        }
        this.lastTriggerTimestamps.put(var2, var3);
        return true;
    }

    private void checkPlayers() {
        if (StrikePractice.random.nextDouble() < 0.01) {
            this.cleanupTimestamps();
        }
        for (Fight var2 : AbstractFight.getFights().values()) {
            if (!var2.hasEnded() && var2.hasStarted() && var2.getKit() != null) {
                BattleKit var3 = var2.getKit();
                String var4 = var3.getName();
                boolean var5 = var3.isBedwars() || var3.isParkour() || var3.isBridges();
                boolean var6 = false;
                if (var5
                        || (var6 = var4.contains("sumo") || var4.contains("spleef"))
                        || var3.isNoDamage()) {
                    boolean var7 = var6 || var3.isParkour();
                    for (Player var9 : var2.getPlayersInFight()) {
                        if (!this.plugin.getSpectatorHandler().isSpectator(var9)) {
                            boolean var10 = false;
                            Location var11 = var9.getLocation();
                            if (!var9.isDead()
                                    && (var11.getBlockY() < this.instaVoidYLevel
                                            || (var10 = var7 && this.isWater(var11)))
                                    && this.canTrigger(var9)) {
                                if (var10) {
                                    if (var3.isParkour()) {
                                        SPDebugger.debug(
                                                "Player "
                                                        + var9.getName()
                                                        + " considered dead due to insta-void in parkour");
                                        Location var14 = BedWars.getOwnSpawn(var9, var2);
                                        Teleporter.teleport(var9, var14);
                                        continue;
                                    }
                                    if (!var6) {
                                        continue;
                                    }
                                }
                                BestOf var12 = null;
                                if (var2 instanceof BestOfFight) {
                                    BestOfFight var13 = (BestOfFight) var2;
                                    var12 = var13.getBestOf();
                                    if (var13.isBreakTime()) {
                                        break;
                                    }
                                }
                                if (var12 != null && !var12.endsNow(var9.getUniqueId())) {
                                    Scheduler.ensureMainThread(
                                            () -> {
                                                SPDebugger.debug(
                                                        "Player "
                                                                + var9.getName()
                                                                + " considered dead in best of fight due to insta-void");
                                                if (var3.isBedwars()) {
                                                    BedWars.handleDeathDefault(var9);
                                                } else if (var3.isBridges()) {
                                                    BedWars.respawnDefault(var9);
                                                } else {
                                                    var2.handleDeath(var9);
                                                }
                                            });
                                } else {
                                    Scheduler.ensureMainThread(
                                            () -> {
                                                SPDebugger.debug(
                                                        "Player "
                                                                + var9.getName()
                                                                + " considered dead due to insta-void");
                                                if (var3.isBedwars()) {
                                                    BedWars.handleDeathDefault(var9);
                                                } else if (var3.isBridges()) {
                                                    BedWars.respawnDefault(var9);
                                                } else {
                                                    var9.setHealth(0.0);
                                                }
                                            });
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void cancel() {
        super.cancel();
        this.lastTriggerTimestamps.clear();
    }

    private void cleanupTimestamps() {
        long var1 = System.currentTimeMillis();
        long var3 = 60000L;
        this.lastTriggerTimestamps.entrySet().removeIf(var4 -> var1 - var4.getValue() > var3);
    }
}
