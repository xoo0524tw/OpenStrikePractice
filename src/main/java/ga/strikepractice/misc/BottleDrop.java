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

    public BottleDrop(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (event.getItem().getType() != Material.POTION) {
            return;
        }

        Player player = event.getPlayer();
        Scheduler.runLater(() ->
                ItemStackUtil.removeItems(player.getInventory(), new ItemStack(Material.GLASS_BOTTLE), 1), 2L);
    }
}
