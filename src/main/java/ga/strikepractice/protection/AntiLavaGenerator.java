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
    public void onFromTo(BlockFromToEvent event) {
        Material type = event.getBlock().getType();
        Material material = type != Material.WATER && type != Material.STATIONARY_WATER
                ? Material.WATER : Material.LAVA;
        Material expectedMaterial = type != Material.WATER && type != Material.STATIONARY_WATER
                ? Material.STATIONARY_WATER : Material.STATIONARY_LAVA;
        for (BlockFace blockFace : BlockUtil.blockFaces) {
            Block relative = event.getBlock().getRelative(blockFace, 1);
            if (relative.getType() == material || relative.getType() == expectedMaterial) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
