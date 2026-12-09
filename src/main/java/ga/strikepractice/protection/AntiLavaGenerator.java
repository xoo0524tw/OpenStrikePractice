package ga.strikepractice.protection;

import ga.strikepractice.utils.BlockUtil;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFromToEvent;

public class AntiLavaGenerator implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onFromTo(BlockFromToEvent var1) {
        Material var2 = var1.getBlock().getType();
        Material var3 =
                var2 != Material.WATER && var2 != Material.STATIONARY_WATER
                        ? Material.WATER
                        : Material.LAVA;
        Material var4 =
                var2 != Material.WATER && var2 != Material.STATIONARY_WATER
                        ? Material.STATIONARY_WATER
                        : Material.STATIONARY_LAVA;
        for (BlockFace var8 : BlockUtil.blockFaces) {
            Block var9 = var1.getBlock().getRelative(var8, 1);
            if (var9.getType() == var3 || var9.getType() == var4) {
                var1.setCancelled(true);
                return;
            }
        }
    }
}
