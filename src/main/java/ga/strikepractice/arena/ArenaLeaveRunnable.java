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

    public ArenaLeaveRunnable(StrikePractice plugin) {
        this.runTaskTimerAsynchronously(this.plugin = plugin, 200L, 200L);
    }

    public void run() {
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (this.shouldCheckPlayer(onlinePlayer)) {
                this.checkPlayerBounds(onlinePlayer);
            }
        }
    }

    private boolean shouldCheckPlayer(Player player) {
        if (player.hasMetadata(IN_STORM)) {
            return false;
        }
        Fight fight = AbstractFight.getCurrentFight(player);
        return fight != null && fight.getArena() != null;
    }

    private void checkPlayerBounds(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        Arena arena = fight.getArena();
        if (!arena.hasCornersSet()) {
            return;
        }

        if (arena.getCorner1().getWorld() != player.getWorld()) {
            return;
        }

        boolean isOutsideArena = this.isOutsideArena(player, arena);
        if (isOutsideArena) {
            new ArenaLeaveRunnable.ForcefieldDamage(player);
        }
    }

    private boolean isOutsideArena(Player player, Arena arena) {
        return arena instanceof DefaultArena
                ? !((DefaultArena) arena).containsChunk(player.getLocation().getChunk())
                : !LocationUtil.isInsideRegion(player.getLocation(), arena.getCorner1(), arena.getCorner2());
    }

    private class ForcefieldDamage extends BukkitRunnable {
        private final Player player;
        private int counter = 0;

        public ForcefieldDamage(Player player) {
            this.player = player;
            player.setMetadata(ArenaLeaveRunnable.IN_STORM,
                    new FixedMetadataValue(ArenaLeaveRunnable.this.plugin, true));
            this.runTaskTimer(ArenaLeaveRunnable.this.plugin, 10L, 10L);
        }

        public void run() {
            if (this.isPlayerDead()) {
                this.stopAndCleanup();
            } else {
                Fight fight = AbstractFight.getCurrentFight(this.player);
                if (this.isFightEnded(fight)) {
                    this.stopAndCleanup();
                } else {
                    Arena arena = fight.getArena();
                    if (!this.isOutsideCorners(arena)) {
                        this.cleanupPlayer();
                        this.cancel();
                    } else {
                        this.counter++;
                        this.applyStormEffects(arena);
                    }
                }
            }
        }

        private boolean isPlayerDead() {
            return this.player == null || this.player.isDead();
        }

        private boolean isFightEnded(Fight fight) {
            return fight == null || fight.hasEnded();
        }

        private boolean isOutsideCorners(Arena arena) {
            return arena.hasCornersSet() && !LocationUtil.isInsideRegion(
                    this.player.getLocation(), arena.getCorner1(), arena.getCorner2());
        }

        private void applyStormEffects(Arena arena) {
            if (!this.shouldTickEffect()) {
                return;
            }

            if (this.counter > 5) {
                this.applyStormDamage(arena);
                this.setStormWeather();
            }
            this.sendLeaveWarning();
            this.applyRandomKnockback();
            this.strikeStormLightning();
        }

        private boolean shouldTickEffect() {
            return this.counter > 60 || this.counter % 2 == 0;
        }

        private void applyStormDamage(Arena arena) {
            double stormWallBaseDamage = ArenaLeaveRunnable.this.plugin.getConfiguration()
                    .getDouble("storm-wall.base-damage", 1.0);
            double stormWallTimeMultiplier = ArenaLeaveRunnable.this.plugin.getConfiguration()
                    .getDouble("storm-wall.time-multiplier", 0.5);
            double stormWallDistanceMultiplier = ArenaLeaveRunnable.this.plugin.getConfiguration()
                    .getDouble("storm-wall.distance-multiplier", 0.1);
            double elapsedDamage = this.counter * 0.5;
            double cornerDistance = this.distanceToNearestCorner(arena);
            double damage = stormWallBaseDamage + elapsedDamage * stormWallTimeMultiplier
                    + cornerDistance * stormWallDistanceMultiplier;
            this.player.damage(damage);
        }

        private double distanceToNearestCorner(Arena arena) {
            double firstDistance = this.player.getLocation().distance(arena.getCorner1());
            double secondDistance = this.player.getLocation().distance(arena.getCorner2());
            return Math.min(firstDistance, secondDistance);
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
            if (!(this.counter > 15)) {
                return;
            }

            if (StrikePractice.random.nextInt(3) != 0) {
                return;
            }

            Vector vector = new Vector(StrikePractice.random.nextDouble() - 0.5,
                    StrikePractice.random.nextDouble() - 0.5, StrikePractice.random.nextDouble() - 0.5);
            this.player.setVelocity(this.player.getVelocity().add(vector));
        }

        private void strikeStormLightning() {
            if (this.counter % 3 != 0) {
                return;
            }

            if (!StrikePractice.random.nextBoolean()) {
                return;
            }

            Location location = LocationUtil.addRandomOffset(this.player.getLocation(), 24, false);
            ArenaLeaveRunnable.this.plugin.getNMSProvider().getAccess().strikeLightning(this.player, location);
            SoundManager.playSoundForPlayer(this.player, location, "AMBIENCE_THUNDER", 2.0F, 1.0F);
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
