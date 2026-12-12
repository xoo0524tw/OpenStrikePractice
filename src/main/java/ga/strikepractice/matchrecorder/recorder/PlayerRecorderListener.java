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
    public void onDeath(PlayerDeathEvent event) {
        if (!activeRecorders.containsKey(event.getEntity().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getEntity().getUniqueId());
        if (playerRecorder.record.getDeath() == 0) {
            playerRecorder.record.setDeath(playerRecorder.tick);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player && event.getCause() == DamageCause.ENTITY_ATTACK
                && activeRecorders.containsKey(event.getEntity().getUniqueId()))) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getEntity().getUniqueId());
        if (playerRecorder.record.getTookDamage().containsKey(playerRecorder.tick)) {
            return;
        }

        boolean fireDamage = event.getCause() == DamageCause.FIRE || event.getCause() == DamageCause.FIRE_TICK
                || event.getCause() == DamageCause.LAVA;
        playerRecorder.record.getTookDamage().put(playerRecorder.tick, new Damage(false, false, fireDamage));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player
                && activeRecorders.containsKey(event.getEntity().getUniqueId()))) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getEntity().getUniqueId());
        boolean isPlayer = event.getDamager() instanceof Player
                && ((Player) event.getDamager()).getItemInHand() != null && ((Player) event.getDamager())
                .getItemInHand().getEnchantmentLevel(Enchantment.DAMAGE_ALL) > 0;
        boolean attackerAirborne = !event.getDamager().isOnGround();
        playerRecorder.record.getTookDamage().put(playerRecorder.tick,
                new Damage(isPlayer, attackerAirborne, event.getEntity().getFireTicks() > 0));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (!(event.getAnimationType() == PlayerAnimationType.ARM_SWING && event.getPlayer() != null
                && activeRecorders.containsKey(event.getPlayer().getUniqueId()))) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        if (!playerRecorder.record.getSwung().contains(playerRecorder.tick)
                && !playerRecorder.record.getSwung().contains(playerRecorder.tick - 1)) {
            playerRecorder.record.getSwung().add(playerRecorder.tick);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        playerRecorder.record.getBlocksBroken()
                .put(playerRecorder.getLastSwung() > 0 ? playerRecorder.getLastSwung() : 10,
                new SimpleEntry<>(LocationUtil.subtractCoordinates(event.getBlock().getLocation(),
                playerRecorder.relativeLocation), playerRecorder.tick - playerRecorder.getLastSwung()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        ProjectileSource projectileSource = event.getEntity().getShooter();
        if (!(projectileSource != null && projectileSource instanceof Player)) {
            return;
        }

        Player player = (Player) projectileSource;
        if (!activeRecorders.containsKey(player.getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(player.getUniqueId());
        playerRecorder.record.getProjectiles().put(playerRecorder.tick,
                new SerializableProjectile(event.getEntity(), playerRecorder.tick));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        Map<Location, SimpleItem> blocksPlaced = playerRecorder.record.getBlocksPlaced()
                .getOrDefault(playerRecorder.tick, new HashMap<>());
        blocksPlaced.put(LocationUtil.subtractCoordinates(
                event.getBlockPlaced().getLocation(), playerRecorder.relativeLocation),
                new SimpleItem(event.getBlock().getType(), event.getBlock().getData()));
        playerRecorder.record.getBlocksPlaced().put(playerRecorder.tick, blocksPlaced);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemChange(PlayerItemHeldEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        playerRecorder.record.getItemsInHand().put(playerRecorder.tick,
                new SimpleItem(event.getPlayer().getInventory().getItem(event.getNewSlot())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        Material water = Material.WATER;
        if (event.getBucket() == Material.LAVA_BUCKET) {
            water = Material.LAVA;
        }
        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        Map<Location, SimpleItem> blocksPlaced = playerRecorder.record.getBlocksPlaced()
                .getOrDefault(playerRecorder.tick, new HashMap<>());
        Location location = event.getBlockClicked().getRelative(event.getBlockFace()).getLocation();
        blocksPlaced.put(LocationUtil.subtractCoordinates(location, playerRecorder.relativeLocation),
                new SimpleItem(water, (short) 0));
        playerRecorder.record.getBlocksPlaced().put(playerRecorder.tick, blocksPlaced);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        Location location = event.getBlockClicked().getRelative(event.getBlockFace()).getLocation();
        SimpleEntry<Location, Integer> simpleEntry =
                new SimpleEntry<>(LocationUtil.subtractCoordinates(location, playerRecorder.relativeLocation), 0);
        playerRecorder.record.getBlocksBroken().put(playerRecorder.tick, simpleEntry);
    }

    @EventHandler
    public void onPlayerToggleSprint(PlayerToggleSprintEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        playerRecorder.record.getSprints().put(playerRecorder.tick, event.isSprinting());
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        if (!activeRecorders.containsKey(event.getPlayer().getUniqueId())) {
            return;
        }

        PlayerRecorder playerRecorder = activeRecorders.get(event.getPlayer().getUniqueId());
        playerRecorder.record.getSneaks().put(playerRecorder.tick, event.isSneaking());
    }
}
