package ga.strikepractice.arena.blockupdater;

import org.bukkit.Location;
import org.bukkit.Material;

public class BukkitBlockUpdater implements BlockUpdater {

    @Override
    public void setBlock(Location var1, Material var2, byte var3) {
        var1.getBlock().setType(var2);
        var1.getBlock().setData(var3);
        var1.getBlock().getState().update(false);
    }
}
