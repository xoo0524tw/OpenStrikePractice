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
    private final Map<UUID, FireballsListener.FireballCooldown> cooldowns = new ConcurrentHashMap<>();

    private final StrikePractice plugin;
    private final DecimalFormat cooldownFormat;

    public FireballsListener(StrikePractice plugin) {
        this.plugin = plugin;
        this.cooldownFormat =
                new DecimalFormat(plugin.getConfiguration().getString("fireball.cooldown.format", "0"));

        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::refreshCooldowns, 0L,
                plugin.getConfiguration().getInt("fireball.cooldown.interval", 2).intValue());
    }

    private void refreshCooldowns() {
        cooldowns.entrySet().removeIf(this::refreshCooldown);
    }

    private boolean refreshCooldown(Map.Entry<UUID, FireballCooldown> entry) {
        UUID playerId = entry.getKey();
        if (playerId == null) {
            return true;
        }
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return true;
        }

        FireballCooldown cooldown = entry.getValue();
        boolean expired = cooldown.hasExpired();
        for (ItemStack item : player.getInventory()) {
            if (item != null && item.getType() == Material.FIREBALL) {
                updateCooldownLabel(item, cooldown, expired);
            }
        }
        return expired;
    }

    private void updateCooldownLabel(ItemStack item, FireballCooldown cooldown, boolean expired) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        String template = plugin.getConfiguration().getString("fireball.cooldown.fireball-name");
        if (template == null || template.isEmpty() || "false".equalsIgnoreCase(template)) {
            return;
        }

        String label = null;
        if (!expired) {
            String remaining = cooldownFormat.format(cooldown.getRemainingSeconds());
            label = CommonUtil.translateColors(template.replace("<time>", remaining));
        }
        meta.setDisplayName(label);
        item.setItemMeta(meta);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager().getType() != EntityType.FIREBALL) {
            return;
        }

        Fireball fireball = (Fireball) event.getDamager();
        SPDebugger.debug(() -> "Damage taken by fireball, shooter: " + fireball.getShooter());
        if (!(fireball.getShooter() instanceof Player && fireball.getShooter().equals(event.getEntity()))) {
            return;
        }

        double fireballShooterDamageMultiplier = event.getFinalDamage() * this.plugin
                .getConfiguration().getDouble("fireball.shooter-damage-multiplier");
        SPDebugger.debug(() -> "Fireball shooter damage: " + fireballShooterDamageMultiplier
                + " (original: " + event.getDamage() + ", original final: " + event.getFinalDamage() + ")");
        event.setDamage(fireballShooterDamageMultiplier);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity2(EntityDamageByEntityEvent event) {
        if (event.getDamager().getType() != EntityType.PRIMED_TNT) {
            return;
        }

        TNTPrimed tntPrimed = (TNTPrimed) event.getDamager();
        Entity entity = tntPrimed.getSource();
        if (tntPrimed.hasMetadata("TNTSource")) {
            entity = (Entity) ((MetadataValue) tntPrimed.getMetadata("TNTSource").get(0)).value();
        }
        if (entity != null) {
            Entity sourceEntity = entity;
            SPDebugger.debug(() -> "Damage taken by tnt, source: " + sourceEntity.getName());
        }
        if (!(entity instanceof Player && entity.equals(event.getEntity()))) {
            return;
        }

        double tntSourceDamageMultiplier = event.getFinalDamage()
                * this.plugin.getConfiguration().getDouble("tnt.source-damage-multiplier");
        SPDebugger.debug(() -> "tnt source damage: " + tntSourceDamageMultiplier
                + " (original: " + event.getDamage() + ", original final: " + event.getFinalDamage() + ")");
        event.setDamage(tntSourceDamageMultiplier);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (player.hasMetadata("StrikePracticeProtected")) {
            return;
        }

        ItemStack item = event.getItem();
        if (!(item != null && item.getType() == Material.FIREBALL && event.getAction() != null)) {
            return;
        }

        if (!event.getAction().name().contains("RIGHT")) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(player);
        if (!(fight != null && fight.hasStarted() && !fight.hasEnded())) {
            return;
        }

        BattleKit kit = fight.getKit();
        if (!(kit != null && kit.isShootFireballs())) {
            return;
        }

        event.setCancelled(true);
        FireballsListener.FireballCooldown fireballCooldown = this.cooldowns.get(player.getUniqueId());
        if (fireballCooldown != null && !fireballCooldown.hasExpired()) {
            return;
        }
        if (this.plugin.getConfiguration().getBoolean("fireball.cooldown.enabled", true)) {
            this.cooldowns.put(player.getUniqueId(), new FireballsListener.FireballCooldown(this.plugin
                    .getConfiguration().getInt("fireball.cooldown.cooldown", 2)));
        }
        Fireball fireball = (Fireball) player.launchProjectile(Fireball.class);
        fireball.setVelocity(player.getLocation().getDirection().multiply(1));
        kit.giveKitMeta(fireball);
        Scheduler.runLater(() -> {
            if (!fireball.isDead()) {
                fireball.remove();
            }
        },
        100L);
        if (player.getItemInHand() == null || player.getItemInHand().getType() != Material.FIREBALL) {
            ItemStackUtil.removeItems(player.getInventory(), event.getItem(), 1);
        } else if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().remove(item);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        EntityType entityType = event.getEntityType();
        if (!(entityType == EntityType.FIREBALL || entityType == EntityType.PRIMED_TNT)) {
            return;
        }

        BattleKit kit = BattleKit.getCurrentKit(event.getEntity());
        if (kit == null) {
            return;
        }

        if (!(entityType != EntityType.FIREBALL || kit.isFireballJumps())) {
            return;
        }

        if (!(entityType != EntityType.PRIMED_TNT || kit.isTNTJumps())) {
            return;
        }

        SPDebugger.debug(entityType.name() + " explosion");
        event.setYield(kit.isBuild() ? 2.0F : 0.0F);
        String explosionType = entityType == EntityType.FIREBALL ? "fireball" : "tnt";
        double radiusX = this.plugin.getConfiguration().getDouble(explosionType + ".knockback.radius.x");
        double radiusY = this.plugin.getConfiguration().getDouble(explosionType + ".knockback.radius.y");
        double radiusZ = this.plugin.getConfiguration().getDouble(explosionType + ".knockback.radius.z");
        for (Entity entity : event.getEntity().getNearbyEntities(radiusX, radiusY, radiusZ)) {
            if (entity instanceof Player) {
                Player player = (Player) entity;
                GameMode gameMode = player.getGameMode();
                if (this.plugin.getSpectatorHandler().isSpectator(player)
                        || gameMode == GameMode.CREATIVE || gameMode == GameMode.SPECTATOR) {
                    SPDebugger.debug(() -> "Skipping fireball for spectator/creative player: " + player.getName());
                    continue;
                }
            }
            SPDebugger.debug(() -> "Knocking player/entity: " + entity.getName() + " with a " + entityType.name());
            this.applyExplosionKnockback(entity, explosionType, event.getLocation());
        }
    }

    private void applyExplosionKnockback(Entity entity, String name, Location location) {
        double horizontalVelocity = Math.max(-4.0, Math.min(4.0,
                -this.plugin.getConfiguration().getDouble(name + ".knockback.multiplier", 3.0)));
        double verticalVelocity = Math.max(-4.0, Math.min(4.0,
                this.plugin.getConfiguration().getDouble(name + ".knockback.y-force", 1.5)));
        Vector vector = location.toVector().subtract(entity.getLocation().toVector());
        if (vector.lengthSquared() > 0.0) {
            vector = vector.normalize().multiply(horizontalVelocity).setY(verticalVelocity);
        } else {
            vector = new Vector(0.0, verticalVelocity, 0.0);
        }
        if (Double.isFinite(vector.getX()) && Double.isFinite(vector.getY()) && Double.isFinite(vector.getZ())) {
            entity.setVelocity(vector);
        } else {
            entity.setVelocity(new Vector(0.0, verticalVelocity, 0.0));
        }
    }

    public static class FireballCooldown {
        private final long createdAt = System.currentTimeMillis();

        private final int durationSeconds;

        public FireballCooldown(int durationSeconds) {
            this.durationSeconds = durationSeconds;
        }

        public long getRemainingSeconds() {
            long durationMillis = TimeUnit.SECONDS.toMillis(this.durationSeconds)
                    - (System.currentTimeMillis() - this.createdAt);
            return durationMillis < 0L ? 0L : TimeUnit.MILLISECONDS.toSeconds(durationMillis);
        }

        public boolean hasExpired() {
            return System.currentTimeMillis() - this.createdAt > TimeUnit.SECONDS.toMillis(this.durationSeconds);
        }
    }
}
