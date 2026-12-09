package ga.strikepractice.tools;

import org.bukkit.Chunk;
import org.bukkit.plugin.Plugin;

import java.util.Collection;

public final class WorldTools {
    public static void addChunkTickets(Collection<Chunk> var0, Plugin var1) {
        for (Chunk var3 : var0) {
            var3.addPluginChunkTicket(var1);
        }
    }

    public static void removeChunkTickets(Collection<Chunk> var0, Plugin var1) {
        for (Chunk var3 : var0) {
            var3.removePluginChunkTicket(var1);
        }
    }

    public static void addChunkTicket(Chunk var0, Plugin var1) {
        var0.addPluginChunkTicket(var1);
    }

    public static void removeChunkTicket(Chunk var0, Plugin var1) {
        var0.removePluginChunkTicket(var1);
    }
}
