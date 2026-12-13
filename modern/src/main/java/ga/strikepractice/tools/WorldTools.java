package ga.strikepractice.tools;

import org.bukkit.Chunk;
import org.bukkit.plugin.Plugin;

import java.util.Collection;

public final class WorldTools {
    public static void addChunkTickets(Collection<Chunk> chunks, Plugin plugin) {
        for (Chunk chunk : chunks) {
            chunk.addPluginChunkTicket(plugin);
        }
    }

    public static void removeChunkTickets(Collection<Chunk> chunks, Plugin plugin) {
        for (Chunk chunk : chunks) {
            chunk.removePluginChunkTicket(plugin);
        }
    }

    public static void addChunkTicket(Chunk chunk, Plugin plugin) {
        chunk.addPluginChunkTicket(plugin);
    }

    public static void removeChunkTicket(Chunk chunk, Plugin plugin) {
        chunk.removePluginChunkTicket(plugin);
    }
}
