package ga.strikepractice.scoreboard;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class HealthBarListener implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent var1) {
        if (var1.getEntity() instanceof Player && var1.getDamage() > 0.0) {
            HealthBar.queueHealthUpdate((Player) var1.getEntity());
        }
    }

    @EventHandler
    public void onEntityRegainHealth(EntityRegainHealthEvent var1) {
        if (var1.getEntity() instanceof Player) {
            HealthBar.queueHealthUpdate((Player) var1.getEntity());
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent var1) {
        HealthBar.queueHealthUpdate(var1.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        HealthBar.removeHealthBar(var1.getPlayer());
    }
}
