package ga.strikepractice.protection;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

public class SpawnDamageListener implements Listener {
    private final StrikePractice plugin;

    public SpawnDamageListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent var1) {
        Entity var2 = var1.getEntity();
        if (var2 instanceof Player) {
            Player var3 = (Player) var2;
            if (!AbstractFight.isInFight(var3) && !PvPEvent.isInEvent(var3)) {
                var1.setCancelled(true);
            }
        }
    }
}
