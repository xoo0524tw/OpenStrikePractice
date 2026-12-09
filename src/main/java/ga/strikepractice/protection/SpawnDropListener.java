package ga.strikepractice.protection;

import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;

public class SpawnDropListener implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent var1) {
        if (!AbstractFight.isInFight(var1.getPlayer())) {
            var1.setCancelled(true);
        } else {
            PvPEvent var2 = PvPEvent.getEvent(var1.getPlayer());
            if (var2 != null && !var2.hasStarted()) {
                var1.setCancelled(true);
            }
        }
    }
}
