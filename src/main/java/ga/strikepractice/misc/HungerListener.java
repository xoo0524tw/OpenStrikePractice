package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;

public class HungerListener implements Listener {
    private final StrikePractice plugin;

    public HungerListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (!AbstractFight.isInFight(entity)) {
            event.setFoodLevel(20);
        }
    }
}
