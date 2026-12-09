package ga.strikepractice.protection;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockIgniteEvent.IgniteCause;

public class AntiFireListener implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onFireDestroyBlock(BlockBurnEvent var1) {
        var1.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent var1) {
        if (var1.getCause() != IgniteCause.FLINT_AND_STEEL) {
            var1.setCancelled(true);
        }
    }
}
