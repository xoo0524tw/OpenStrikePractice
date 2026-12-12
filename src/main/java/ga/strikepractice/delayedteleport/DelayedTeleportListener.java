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

    public DelayedTeleportListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (!entity.hasMetadata("StrikePracticeDelayedTeleport")) {
            return;
        }

        MetadataValue metadataValue = this.plugin.getMetadata(entity, "StrikePracticeDelayedTeleport");
        if (metadataValue != null && metadataValue.value() != null
                && metadataValue.value() instanceof DelayedTeleport) {
            DelayedTeleport delayedTeleport = (DelayedTeleport) metadataValue.value();
            delayedTeleport.cancelTeleport();
        }
    }
}
