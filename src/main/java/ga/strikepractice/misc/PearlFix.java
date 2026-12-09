package ga.strikepractice.misc;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public class PearlFix implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent var1) {
        if (var1.getCause().equals(TeleportCause.ENDER_PEARL)) {
            Location var2 = var1.getTo();
            var2.setX(var2.getBlockX() + 0.5);
            var2.setZ(var2.getBlockZ() + 0.5);
            var1.setTo(var2);
        }
    }
}
