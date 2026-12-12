package ga.strikepractice.arena.blockupdater;

import ga.strikepractice.arena.CachedBlockChange;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

public interface BlockUpdater {
    void setBlock(Location location, Material material, byte data);

    default void resetBlock(CachedBlockChange cachedBlockChange) {
        Location location = cachedBlockChange.getLocation();
        if (SPDebugger.getTRACE()) {
            Block block = location.getBlock();
            SPDebugger.trace("Resetting block change " + cachedBlockChange + " at "
                    + new SerializableLocation(location) + " from " + block.getType() + ":" + block.getData()
                    + " to " + cachedBlockChange.getOldMaterial() + ":" + cachedBlockChange.getOldData());
        }
        this.setBlock(location, cachedBlockChange.getOldMaterial(), (byte) cachedBlockChange.getOldData());
    }
}
