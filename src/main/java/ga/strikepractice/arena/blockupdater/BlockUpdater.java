package ga.strikepractice.arena.blockupdater;

import ga.strikepractice.arena.CachedBlockChange;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

public interface BlockUpdater {

    void setBlock(Location var1, Material var2, byte var3);

    default void resetBlock(CachedBlockChange var1) {
        Location var2 = var1.getLocation();
        if (SPDebugger.getTRACE()) {
            Block var3 = var2.getBlock();
            SPDebugger.trace(
                    "Resetting block change "
                            + var1
                            + " at "
                            + new SerializableLocation(var2)
                            + " from "
                            + var3.getType()
                            + ":"
                            + var3.getData()
                            + " to "
                            + var1.getOldMaterial()
                            + ":"
                            + var1.getOldData());
        }
        this.setBlock(var2, var1.getOldMaterial(), (byte) var1.getOldData());
    }
}
