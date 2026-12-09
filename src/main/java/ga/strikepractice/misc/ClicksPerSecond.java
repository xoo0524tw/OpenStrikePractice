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

    public ClicksPerSecond(StrikePractice var1) {
        (new BukkitRunnable() {

                    public void run() {
                        long var1x = System.currentTimeMillis();
                        for (Player var4 : Bukkit.getOnlinePlayers()) {
                            UUID var5 = var4.getUniqueId();
                            long var6 = ClicksPerSecond.lastResetTime.getOrDefault(var5, 0L);
                            if (var6 < var1x - 1000L) {
                                int var8 = ClicksPerSecond.clickCount.getOrDefault(var5, 0);
                                ClicksPerSecond.currentCps.put(var4.getUniqueId(), var8);
                                ClicksPerSecond.lastResetTime.put(var5, var1x);
                                ClicksPerSecond.clickCount.put(var5, 0);
                            }
                        }
                    }
                })
                .runTaskTimerAsynchronously(var1, 10L, 10L);
    }

    private void recordClick(Player var1) {
        UUID var2 = var1.getUniqueId();
        int var3 = clickCount.getOrDefault(var2, 0);
        long var4 = System.currentTimeMillis();
        if (lastResetTime.getOrDefault(var2, 0L) < var4 - 1000L) {
            currentCps.put(var2, var3);
            lastResetTime.put(var2, var4);
            clickCount.put(var2, 0);
        } else {
            clickCount.put(var2, var3 + 1);
        }
    }

    @EventHandler
    public void onClick(PlayerInteractEvent var1) {
        if (var1.getAction().equals(Action.LEFT_CLICK_AIR)) {
            Player var2 = var1.getPlayer();
            if (var2.getItemInHand() != null
                    && var2.getItemInHand().getType() == Material.FISHING_ROD) {
                return;
            }
            this.recordClick(var2);
        }
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent var1) {
        if (var1.getDamager() instanceof Player) {
            this.recordClick((Player) var1.getDamager());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        UUID var2 = var1.getPlayer().getUniqueId();
        clickCount.remove(var2);
        currentCps.remove(var2);
        lastResetTime.remove(var2);
    }

    public static int getCPS(Player var0) {
        return currentCps.getOrDefault(var0.getUniqueId(), 0);
    }
}
