package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;

public class BottleDrop implements Listener {
    private final StrikePractice plugin;

    public BottleDrop(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent var1) {
        if (var1.getItem().getType() == Material.POTION) {
            Player var2 = var1.getPlayer();
            Scheduler.runLater(
                    () ->
                            ItemStackUtil.removeItems(
                                    var2.getInventory(), new ItemStack(Material.GLASS_BOTTLE), 1),
                    2L);
        }
    }
}
