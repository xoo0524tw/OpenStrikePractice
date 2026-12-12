package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class ParkourListener implements Listener {
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!(event.getAction().equals(Action.PHYSICAL)
                && event.getClickedBlock().getType().toString().contains("PLATE"))) {
            return;
        }

        Player player = event.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null && fight.getKit().isParkour()) {
            StrikePractice.getAPI().forceWinRound(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player player = ((Player) event.getEntity()).getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null && fight.getKit() != null && fight.getKit().isParkour()) {
            event.setCancelled(true);
        }
    }
}
