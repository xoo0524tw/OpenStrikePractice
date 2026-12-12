package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClicksPerSecond implements Listener {
    private static final Map<UUID, Integer> currentCps = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> lastResetTime = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> clickCount = new ConcurrentHashMap<>();

    public ClicksPerSecond(StrikePractice plugin) {
        (new BukkitRunnable() {
            public void run() {
                long now = System.currentTimeMillis();
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    UUID playerId = onlinePlayer.getUniqueId();
                    long lastReset = ClicksPerSecond.lastResetTime.getOrDefault(playerId, 0L);
                    if (lastReset < now - 1000L) {
                        int clicks = ClicksPerSecond.clickCount.getOrDefault(playerId, 0);
                        ClicksPerSecond.currentCps.put(onlinePlayer.getUniqueId(), clicks);
                        ClicksPerSecond.lastResetTime.put(playerId, now);
                        ClicksPerSecond.clickCount.put(playerId, 0);
                    }
                }
            }
        }).runTaskTimerAsynchronously(plugin, 10L, 10L);
    }

    private void recordClick(Player player) {
        UUID playerId = player.getUniqueId();
        int clicks = clickCount.getOrDefault(playerId, 0);
        long now = System.currentTimeMillis();
        if (lastResetTime.getOrDefault(playerId, 0L) < now - 1000L) {
            currentCps.put(playerId, clicks);
            lastResetTime.put(playerId, now);
            clickCount.put(playerId, 0);
        } else {
            clickCount.put(playerId, clicks + 1);
        }
    }

    @EventHandler
    public void onClick(PlayerInteractEvent event) {
        if (!event.getAction().equals(Action.LEFT_CLICK_AIR)) {
            return;
        }

        Player player = event.getPlayer();
        if (player.getItemInHand() != null && player.getItemInHand().getType() == Material.FISHING_ROD) {
            return;
        }
        this.recordClick(player);
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            this.recordClick((Player) event.getDamager());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        clickCount.remove(playerId);
        currentCps.remove(playerId);
        lastResetTime.remove(playerId);
    }

    public static int getCPS(Player player) {
        return currentCps.getOrDefault(player.getUniqueId(), 0);
    }
}
