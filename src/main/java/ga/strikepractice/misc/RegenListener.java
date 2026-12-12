package ga.strikepractice.misc;

import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;

public class RegenListener implements Listener {
    @EventHandler
    public void onRegen(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player && event.getRegainReason() == RegainReason.SATIATED)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        BattleKit currentKit = BattleKit.getCurrentKit(entity);
        if (currentKit != null && currentKit.getName() != null
                && currentKit.getName().toLowerCase().contains("uhc")) {
            event.setCancelled(true);
        }
    }
}
