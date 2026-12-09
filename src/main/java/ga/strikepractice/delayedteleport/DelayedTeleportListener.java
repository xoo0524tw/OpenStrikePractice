package ga.strikepractice.delayedteleport;

import ga.strikepractice.StrikePractice;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.metadata.MetadataValue;

public class DelayedTeleportListener implements Listener {

    private final StrikePractice plugin;

    public DelayedTeleportListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent var1) {
        if (var1.getEntity() instanceof Player) {
            Player var2 = (Player) var1.getEntity();
            if (var2.hasMetadata("StrikePracticeDelayedTeleport")) {
                MetadataValue var3 = this.plugin.getMetadata(var2, "StrikePracticeDelayedTeleport");
                if (var3 != null
                        && var3.value() != null
                        && var3.value() instanceof DelayedTeleport) {
                    DelayedTeleport var4 = (DelayedTeleport) var3.value();
                    var4.cancelTeleport();
                }
            }
        }
    }
}
