package ga.strikepractice.arena.blockupdater;

import org.bukkit.Location;
import org.bukkit.Material;

public class BukkitBlockUpdater implements BlockUpdater {
    @Override
    public void setBlock(Location location, Material material, byte data) {
        location.getBlock().setType(material);
        location.getBlock().setData(data);
        location.getBlock().getState().update(false);
    }
}
