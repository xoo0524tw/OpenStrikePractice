package ga.strikepractice.matchrecorder.recorder;

import ga.strikepractice.matchrecorder.Damage;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SerializableProjectile;
import ga.strikepractice.utils.SimpleItem;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.util.AbstractMap.SimpleEntry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerRecorderListener implements Listener {

    static Map<UUID, PlayerRecorder> activeRecorders = new ConcurrentHashMap<>();

    @EventHandler
    public void onDeath(PlayerDeathEvent var1) {
        if (activeRecorders.containsKey(var1.getEntity().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getEntity().getUniqueId());
            if (var2.record.getDeath() == 0) {
                var2.record.setDeath(var2.tick);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent var1) {
        if (var1.getEntity() instanceof Player
                && var1.getCause() == DamageCause.ENTITY_ATTACK
                && activeRecorders.containsKey(var1.getEntity().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getEntity().getUniqueId());
            if (!var2.record.getTookDamage().containsKey(var2.tick)) {
                boolean var3 =
                        var1.getCause() == DamageCause.FIRE
                                || var1.getCause() == DamageCause.FIRE_TICK
                                || var1.getCause() == DamageCause.LAVA;
                var2.record.getTookDamage().put(var2.tick, new Damage(false, false, var3));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent var1) {
        if (var1.getEntity() instanceof Player
                && activeRecorders.containsKey(var1.getEntity().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getEntity().getUniqueId());
            boolean var3 =
                    var1.getDamager() instanceof Player
                            && ((Player) var1.getDamager()).getItemInHand() != null
                            && ((Player) var1.getDamager())
                                            .getItemInHand()
                                            .getEnchantmentLevel(Enchantment.DAMAGE_ALL)
                                    > 0;
            boolean var4 = !var1.getDamager().isOnGround();
            var2.record
                    .getTookDamage()
                    .put(var2.tick, new Damage(var3, var4, var1.getEntity().getFireTicks() > 0));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent var1) {
        if (var1.getAnimationType() == PlayerAnimationType.ARM_SWING
                && var1.getPlayer() != null
                && activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            if (!var2.record.getSwung().contains(var2.tick)
                    && !var2.record.getSwung().contains(var2.tick - 1)) {
                var2.record.getSwung().add(var2.tick);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            var2.record
                    .getBlocksBroken()
                    .put(
                            var2.getLastSwung() > 0 ? var2.getLastSwung() : 10,
                            new SimpleEntry<>(
                                    LocationUtil.subtractCoordinates(
                                            var1.getBlock().getLocation(), var2.relativeLocation),
                                    var2.tick - var2.getLastSwung()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent var1) {
        ProjectileSource var2 = var1.getEntity().getShooter();
        if (var2 != null && var2 instanceof Player) {
            Player var3 = (Player) var2;
            if (activeRecorders.containsKey(var3.getUniqueId())) {
                PlayerRecorder var4 = activeRecorders.get(var3.getUniqueId());
                var4.record
                        .getProjectiles()
                        .put(var4.tick, new SerializableProjectile(var1.getEntity(), var4.tick));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            Map var3 = var2.record.getBlocksPlaced().getOrDefault(var2.tick, new HashMap<>());
            var3.put(
                    LocationUtil.subtractCoordinates(
                            var1.getBlockPlaced().getLocation(), var2.relativeLocation),
                    new SimpleItem(var1.getBlock().getType(), var1.getBlock().getData()));
            var2.record.getBlocksPlaced().put(var2.tick, var3);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemChange(PlayerItemHeldEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            var2.record
                    .getItemsInHand()
                    .put(
                            var2.tick,
                            new SimpleItem(
                                    var1.getPlayer().getInventory().getItem(var1.getNewSlot())));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            Material var2 = Material.WATER;
            if (var1.getBucket() == Material.LAVA_BUCKET) {
                var2 = Material.LAVA;
            }
            PlayerRecorder var3 = activeRecorders.get(var1.getPlayer().getUniqueId());
            Map var4 = var3.record.getBlocksPlaced().getOrDefault(var3.tick, new HashMap<>());
            Location var5 = var1.getBlockClicked().getRelative(var1.getBlockFace()).getLocation();
            var4.put(
                    LocationUtil.subtractCoordinates(var5, var3.relativeLocation),
                    new SimpleItem(var2, (short) 0));
            var3.record.getBlocksPlaced().put(var3.tick, var4);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBucketFill(PlayerBucketFillEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            Location var3 = var1.getBlockClicked().getRelative(var1.getBlockFace()).getLocation();
            SimpleEntry var4 =
                    new SimpleEntry<>(
                            LocationUtil.subtractCoordinates(var3, var2.relativeLocation), 0);
            var2.record.getBlocksBroken().put(var2.tick, var4);
        }
    }

    @EventHandler
    public void onPlayerToggleSprint(PlayerToggleSprintEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            var2.record.getSprints().put(var2.tick, var1.isSprinting());
        }
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent var1) {
        if (activeRecorders.containsKey(var1.getPlayer().getUniqueId())) {
            PlayerRecorder var2 = activeRecorders.get(var1.getPlayer().getUniqueId());
            var2.record.getSneaks().put(var2.tick, var1.isSneaking());
        }
    }
}
