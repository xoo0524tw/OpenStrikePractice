package ga.strikepractice.misc;

import org.bukkit.entity.Arrow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;

public class RemoveArrows implements Listener {
    @EventHandler
    public void onProjHit(ProjectileHitEvent var1) {
        if (var1.getEntity() instanceof Arrow) {
            var1.getEntity().remove();
        }
    }
}
