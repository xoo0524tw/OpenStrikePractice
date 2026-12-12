package ga.strikepractice.protection;

import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;

public class SpawnDropListener implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (!AbstractFight.isInFight(event.getPlayer())) {
            event.setCancelled(true);
        } else {
            PvPEvent otherEvent = PvPEvent.getEvent(event.getPlayer());
            if (otherEvent != null && !otherEvent.hasStarted()) {
                event.setCancelled(true);
            }
        }
    }
}
