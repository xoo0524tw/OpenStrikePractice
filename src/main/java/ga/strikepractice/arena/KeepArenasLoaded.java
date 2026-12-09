package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Set;

public final class KeepArenasLoaded {
    public KeepArenasLoaded() {
        StrikePractice var1 = StrikePractice.getInstance();
        Set var2 = var1.getArenasManager().getArenas();
        Integer var5 = var1.getConfiguration().getInt("arena-chunk-radius");
        Integer var6 = var5;
        Integer var10000 = var6 > 0 ? var5 : null;
        int var3 = var10000 != null ? var10000 : 10;
        SPDebugger.debug(
                "Enabling chunk keeping (chunkRadius="
                        + var3
                        + ", "
                        + var2.size()
                        + " arenas, ="
                        + var2.size() * var3 * var3
                        + " chunks)");
        Method var27;
        try {
            Class[] var28 = new Class[] {Plugin.class};
            var27 = Chunk.class.getMethod("addPluginChunkTicket", var28);
        } catch (Exception var24) {
            if (SPDebugger.Companion.getDEBUG()) {
                var24.printStackTrace();
            }
            Bukkit.getLogger()
                    .warning(
                            "keep-arenas-loaded could not be enabled! Probably old server software.");
            var27 = null;
        }
        Method var25 = var27;
        if (var25 != null) {
            Iterable var29 = var2;
            for (Object var8 : var29) {
                Arena var9 = (Arena) var8;
                try {
                    SPDebugger.debug("Keeping " + var9.getName() + " loaded");
                    Chunk var44 = var9.getCenter().getChunk();
                    Chunk var33 = var44;
                    for (int var34 = 0; var34 < var3; var34++) {
                        for (int var38 = 0; var38 < var3; var38++) {
                            int var17 = var3 / 2;
                            Chunk var18 =
                                    var9.getCenter()
                                            .getWorld()
                                            .getChunkAt(
                                                    var33.getX() + var34 - var17,
                                                    var33.getZ() + var38 - var17);
                            Object[] var19 = new Object[] {var1};
                            var25.invoke(var18, var19);
                        }
                    }
                    SPDebugger.debug(var9.getName() + " should be kept loaded now");
                } catch (Exception var23) {
                    Bukkit.getLogger()
                            .warning(
                                    "keep-arenas-loaded failed for arena "
                                            + var9.getName()
                                            + "! probably invalid world or center.");
                    var23.printStackTrace();
                }
            }
        }
    }
}
