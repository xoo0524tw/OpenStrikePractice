package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.util.Vector;

import java.text.DecimalFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class FireballsListener implements Listener {

    private final Map<UUID, FireballsListener.FireballCooldown> cooldowns =
            new ConcurrentHashMap<>();

    private final StrikePractice plugin;

    private final DecimalFormat cooldownFormat;

    public FireballsListener(StrikePractice var1) {
        this.plugin = var1;
        this.cooldownFormat =
                new DecimalFormat(
                        var1.getConfiguration().getString("fireball.cooldown.format", "0"));
        var1.getServer()
                .getScheduler()
                .runTaskTimerAsynchronously(
                        var1,
                        () ->
                                this.cooldowns
                                        .entrySet()
                                        .removeIf(
                                                var2 -> {
                                                    UUID var3 = var2.getKey();
                                                    if (var3 == null) {
                                                        return true;
                                                    }
                                                    Player var4 = Bukkit.getPlayer(var3);
                                                    if (var4 != null && var4.isOnline()) {
                                                        boolean var5 = var2.getValue().hasExpired();
                                                        for (ItemStack var7 : var4.getInventory()) {
                                                            if (var7 != null
                                                                    && var7.getType()
                                                                            == Material.FIREBALL) {
                                                                ItemMeta var8 = var7.getItemMeta();
                                                                if (var8 != null) {
                                                                    String var9 =
                                                                            var1.getConfiguration()
                                                                                    .getString(
                                                                                            "fireball.cooldown.fireball-name");
                                                                    if (var9 != null
                                                                            && !var9.isEmpty()
                                                                            && !"false"
                                                                                    .equalsIgnoreCase(
                                                                                            var9)) {
                                                                        var8.setDisplayName(
                                                                                var5
                                                                                        ? null
                                                                                        : CommonUtil
                                                                                                .translateColors(
                                                                                                        var9
                                                                                                                .replace(
                                                                                                                        "<time>",
                                                                                                                        this
                                                                                                                                .cooldownFormat
                                                                                                                                .format(
                                                                                                                                        var2.getValue()
                                                                                                                                                .getRemainingSeconds()))));
                                                                        var7.setItemMeta(var8);
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        return var5;
                                                    } else {
                                                        return true;
                                                    }
                                                }),
                        0L,
                        var1.getConfiguration().getInt("fireball.cooldown.interval", 2).intValue());
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent var1) {
        if (var1.getDamager().getType() == EntityType.FIREBALL) {
            Fireball var2 = (Fireball) var1.getDamager();
            SPDebugger.debug(() -> "Damage taken by fireball, shooter: " + var2.getShooter());
            if (var2.getShooter() instanceof Player && var2.getShooter().equals(var1.getEntity())) {
                double var3 =
                        var1.getFinalDamage()
                                * this.plugin
                                        .getConfiguration()
                                        .getDouble("fireball.shooter-damage-multiplier");
                SPDebugger.debug(
                        () ->
                                "Fireball shooter damage: "
                                        + var3
                                        + " (original: "
                                        + var1.getDamage()
                                        + ", original final: "
                                        + var1.getFinalDamage()
                                        + ")");
                var1.setDamage(var3);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity2(EntityDamageByEntityEvent var1) {
        if (var1.getDamager().getType() == EntityType.PRIMED_TNT) {
            TNTPrimed var2 = (TNTPrimed) var1.getDamager();
            Entity var3 = var2.getSource();
            if (var2.hasMetadata("TNTSource")) {
                var3 = (Entity) ((MetadataValue) var2.getMetadata("TNTSource").get(0)).value();
            }
            if (var3 != null) {
                Entity var4 = var3;
                SPDebugger.debug(() -> "Damage taken by tnt, source: " + var4.getName());
            }
            if (var3 instanceof Player && var3.equals(var1.getEntity())) {
                double var6 =
                        var1.getFinalDamage()
                                * this.plugin
                                        .getConfiguration()
                                        .getDouble("tnt.source-damage-multiplier");
                SPDebugger.debug(
                        () ->
                                "tnt source damage: "
                                        + var6
                                        + " (original: "
                                        + var1.getDamage()
                                        + ", original final: "
                                        + var1.getFinalDamage()
                                        + ")");
                var1.setDamage(var6);
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent var1) {
        Player var2 = var1.getPlayer();
        if (!var2.hasMetadata("StrikePracticeProtected")) {
            ItemStack var3 = var1.getItem();
            if (var3 != null && var3.getType() == Material.FIREBALL && var1.getAction() != null) {
                if (var1.getAction().name().contains("RIGHT")) {
                    Fight var4 = AbstractFight.getCurrentFight(var2);
                    if (var4 != null && var4.hasStarted() && !var4.hasEnded()) {
                        BattleKit var5 = var4.getKit();
                        if (var5 != null && var5.isShootFireballs()) {
                            var1.setCancelled(true);
                            FireballsListener.FireballCooldown var6 =
                                    this.cooldowns.get(var2.getUniqueId());
                            if (var6 != null && !var6.hasExpired()) {
                                return;
                            }
                            if (this.plugin
                                    .getConfiguration()
                                    .getBoolean("fireball.cooldown.enabled", true)) {
                                this.cooldowns.put(
                                        var2.getUniqueId(),
                                        new FireballsListener.FireballCooldown(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getInt("fireball.cooldown.cooldown", 2)));
                            }
                            Fireball var7 = (Fireball) var2.launchProjectile(Fireball.class);
                            var7.setVelocity(var2.getLocation().getDirection().multiply(1));
                            var5.giveKitMeta(var7);
                            Scheduler.runLater(
                                    () -> {
                                        if (!var7.isDead()) {
                                            var7.remove();
                                        }
                                    },
                                    100L);
                            if (var2.getItemInHand() == null
                                    || var2.getItemInHand().getType() != Material.FIREBALL) {
                                ItemStackUtil.removeItems(var2.getInventory(), var1.getItem(), 1);
                            } else if (var3.getAmount() > 1) {
                                var3.setAmount(var3.getAmount() - 1);
                            } else {
                                var2.getInventory().remove(var3);
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent var1) {
        EntityType var2 = var1.getEntityType();
        if (var2 == EntityType.FIREBALL || var2 == EntityType.PRIMED_TNT) {
            BattleKit var3 = BattleKit.getCurrentKit(var1.getEntity());
            if (var3 != null) {
                if (var2 != EntityType.FIREBALL || var3.isFireballJumps()) {
                    if (var2 != EntityType.PRIMED_TNT || var3.isTNTJumps()) {
                        SPDebugger.debug(var2.name() + " explosion");
                        var1.setYield(var3.isBuild() ? 2.0F : 0.0F);
                        String var4 = var2 == EntityType.FIREBALL ? "fireball" : "tnt";
                        double var5 =
                                this.plugin
                                        .getConfiguration()
                                        .getDouble(var4 + ".knockback.radius.x");
                        double var7 =
                                this.plugin
                                        .getConfiguration()
                                        .getDouble(var4 + ".knockback.radius.y");
                        double var9 =
                                this.plugin
                                        .getConfiguration()
                                        .getDouble(var4 + ".knockback.radius.z");
                        for (Entity var12 : var1.getEntity().getNearbyEntities(var5, var7, var9)) {
                            if (var12 instanceof Player) {
                                Player var13 = (Player) var12;
                                GameMode var14 = var13.getGameMode();
                                if (this.plugin.getSpectatorHandler().isSpectator(var13)
                                        || var14 == GameMode.CREATIVE
                                        || var14 == GameMode.SPECTATOR) {
                                    SPDebugger.debug(
                                            () ->
                                                    "Skipping fireball for spectator/creative player: "
                                                            + var13.getName());
                                    continue;
                                }
                            }
                            SPDebugger.debug(
                                    () ->
                                            "Knocking player/entity: "
                                                    + var12.getName()
                                                    + " with a "
                                                    + var2.name());
                            this.applyExplosionKnockback(var12, var4, var1.getLocation());
                        }
                    }
                }
            }
        }
    }

    private void applyExplosionKnockback(Entity var1, String var2, Location var3) {
        double var4 =
                Math.max(
                        -4.0,
                        Math.min(
                                4.0,
                                -this.plugin
                                        .getConfiguration()
                                        .getDouble(var2 + ".knockback.multiplier", 3.0)));
        double var6 =
                Math.max(
                        -4.0,
                        Math.min(
                                4.0,
                                this.plugin
                                        .getConfiguration()
                                        .getDouble(var2 + ".knockback.y-force", 1.5)));
        Vector var8 = var3.toVector().subtract(var1.getLocation().toVector());
        if (var8.lengthSquared() > 0.0) {
            var8 = var8.normalize().multiply(var4).setY(var6);
        } else {
            var8 = new Vector(0.0, var6, 0.0);
        }
        if (Double.isFinite(var8.getX())
                && Double.isFinite(var8.getY())
                && Double.isFinite(var8.getZ())) {
            var1.setVelocity(var8);
        } else {
            var1.setVelocity(new Vector(0.0, var6, 0.0));
        }
    }

    public static class FireballCooldown {

        private final long createdAt = System.currentTimeMillis();

        private final int durationSeconds;

        public FireballCooldown(int var1) {
            this.durationSeconds = var1;
        }

        public long getRemainingSeconds() {
            long var1 =
                    TimeUnit.SECONDS.toMillis(this.durationSeconds)
                            - (System.currentTimeMillis() - this.createdAt);
            return var1 < 0L ? 0L : TimeUnit.MILLISECONDS.toSeconds(var1);
        }

        public boolean hasExpired() {
            return System.currentTimeMillis() - this.createdAt
                    > TimeUnit.SECONDS.toMillis(this.durationSeconds);
        }
    }
}
