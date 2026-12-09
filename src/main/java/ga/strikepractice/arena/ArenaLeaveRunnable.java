package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SoundManager;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class ArenaLeaveRunnable extends BukkitRunnable {
    private final StrikePractice plugin;
    public static String IN_STORM = "StrikePracticeInStorm";

    public ArenaLeaveRunnable(StrikePractice var1) {
        this.runTaskTimerAsynchronously(this.plugin = var1, 200L, 200L);
    }

    public void run() {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            if (this.shouldCheckPlayer(var2)) {
                this.checkPlayerBounds(var2);
            }
        }
    }

    private boolean shouldCheckPlayer(Player var1) {
        if (var1.hasMetadata(IN_STORM)) {
            return false;
        }
        Fight var2 = AbstractFight.getCurrentFight(var1);
        return var2 != null && var2.getArena() != null;
    }

    private void checkPlayerBounds(Player var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1);
        if (var2 != null) {
            Arena var3 = var2.getArena();
            if (var3.hasCornersSet()) {
                if (var3.getCorner1().getWorld() == var1.getWorld()) {
                    boolean var4 = this.isOutsideArena(var1, var3);
                    if (var4) {
                        new ArenaLeaveRunnable.ForcefieldDamage(var1);
                    }
                }
            }
        }
    }

    private boolean isOutsideArena(Player var1, Arena var2) {
        return var2 instanceof DefaultArena
                ? !((DefaultArena) var2).containsChunk(var1.getLocation().getChunk())
                : !LocationUtil.isInsideRegion(
                        var1.getLocation(), var2.getCorner1(), var2.getCorner2());
    }

    private class ForcefieldDamage extends BukkitRunnable {
        private final Player player;
        private int counter = 0;

        public ForcefieldDamage(Player var2) {
            this.player = var2;
            var2.setMetadata(
                    ArenaLeaveRunnable.IN_STORM,
                    new FixedMetadataValue(ArenaLeaveRunnable.this.plugin, true));
            this.runTaskTimer(ArenaLeaveRunnable.this.plugin, 10L, 10L);
        }

        public void run() {
            if (this.isPlayerDead()) {
                this.stopAndCleanup();
            } else {
                Fight var1 = AbstractFight.getCurrentFight(this.player);
                if (this.isFightEnded(var1)) {
                    this.stopAndCleanup();
                } else {
                    Arena var2 = var1.getArena();
                    if (!this.isOutsideCorners(var2)) {
                        this.cleanupPlayer();
                        this.cancel();
                    } else {
                        this.counter++;
                        this.applyStormEffects(var2);
                    }
                }
            }
        }

        private boolean isPlayerDead() {
            return this.player == null || this.player.isDead();
        }

        private boolean isFightEnded(Fight var1) {
            return var1 == null || var1.hasEnded();
        }

        private boolean isOutsideCorners(Arena var1) {
            return var1.hasCornersSet()
                    && !LocationUtil.isInsideRegion(
                            this.player.getLocation(), var1.getCorner1(), var1.getCorner2());
        }

        private void applyStormEffects(Arena var1) {
            if (this.shouldTickEffect()) {
                if (this.counter > 5) {
                    this.applyStormDamage(var1);
                    this.setStormWeather();
                }
                this.sendLeaveWarning();
                this.applyRandomKnockback();
                this.strikeStormLightning();
            }
        }

        private boolean shouldTickEffect() {
            return this.counter > 60 || this.counter % 2 == 0;
        }

        private void applyStormDamage(Arena var1) {
            double var2 =
                    ArenaLeaveRunnable.this
                            .plugin
                            .getConfiguration()
                            .getDouble("storm-wall.base-damage", 1.0);
            double var4 =
                    ArenaLeaveRunnable.this
                            .plugin
                            .getConfiguration()
                            .getDouble("storm-wall.time-multiplier", 0.5);
            double var6 =
                    ArenaLeaveRunnable.this
                            .plugin
                            .getConfiguration()
                            .getDouble("storm-wall.distance-multiplier", 0.1);
            double var8 = this.counter * 0.5;
            double var10 = this.distanceToNearestCorner(var1);
            double var12 = var2 + var8 * var4 + var10 * var6;
            this.player.damage(var12);
        }

        private double distanceToNearestCorner(Arena var1) {
            double var2 = this.player.getLocation().distance(var1.getCorner1());
            double var4 = this.player.getLocation().distance(var1.getCorner2());
            return Math.min(var2, var4);
        }

        private void setStormWeather() {
            if (this.player.getPlayerWeather() == WeatherType.CLEAR) {
                this.player.setPlayerWeather(WeatherType.DOWNFALL);
            }
        }

        private void sendLeaveWarning() {
            if (this.counter % 5 == 0 || this.counter == 2) {
                ArenaLeaveRunnable.this.plugin.sendMessage(this.player, "cannot-leave-arena");
            }
        }

        private void applyRandomKnockback() {
            if (this.counter > 15) {
                if (StrikePractice.random.nextInt(3) == 0) {
                    Vector var1 =
                            new Vector(
                                    StrikePractice.random.nextDouble() - 0.5,
                                    StrikePractice.random.nextDouble() - 0.5,
                                    StrikePractice.random.nextDouble() - 0.5);
                    this.player.setVelocity(this.player.getVelocity().add(var1));
                }
            }
        }

        private void strikeStormLightning() {
            if (this.counter % 3 == 0) {
                if (StrikePractice.random.nextBoolean()) {
                    Location var1 =
                            LocationUtil.addRandomOffset(this.player.getLocation(), 24, false);
                    ArenaLeaveRunnable.this
                            .plugin
                            .getNMSProvider()
                            .getAccess()
                            .strikeLightning(this.player, var1);
                    SoundManager.playSoundForPlayer(
                            this.player, var1, "AMBIENCE_THUNDER", 2.0F, 1.0F);
                }
            }
        }

        private void stopAndCleanup() {
            this.cleanupPlayer();
            this.cancel();
        }

        private void cleanupPlayer() {
            this.player.removeMetadata(ArenaLeaveRunnable.IN_STORM, ArenaLeaveRunnable.this.plugin);
            this.player.setPlayerWeather(WeatherType.CLEAR);
        }
    }
}
