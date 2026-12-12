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
        StrikePractice plugin = StrikePractice.getInstance();
        Set arenas = plugin.getArenasManager().getArenas();
        Integer arenaChunkRadius = plugin.getConfiguration().getInt("arena-chunk-radius");
        Integer configuredLimit = arenaChunkRadius;
        Integer positiveLimit = configuredLimit > 0 ? arenaChunkRadius : null;
        int chunkLimit = positiveLimit != null ? positiveLimit : 10;
        SPDebugger.debug("Enabling chunk keeping (chunkRadius=" + chunkLimit + ", " + arenas.size()
                + " arenas, =" + arenas.size() * chunkLimit * chunkLimit + " chunks)");
        Method method;
        try {
            Class[] classes = new Class[] {Plugin.class};
            method = Chunk.class.getMethod("addPluginChunkTicket", classes);
        } catch (Exception failure) {
            if (SPDebugger.Companion.getDEBUG()) {
                failure.printStackTrace();
            }
            Bukkit.getLogger().warning("keep-arenas-loaded could not be enabled! Probably old server software.");
            method = null;
        }
        Method resolvedMethod = method;
        if (resolvedMethod != null) {
            Iterable source = arenas;
            for (Object rawArena : source) {
                Arena arena = (Arena) rawArena;
                try {
                    SPDebugger.debug("Keeping " + arena.getName() + " loaded");
                    Chunk chunk = arena.getCenter().getChunk();
                    Chunk currentChunk = chunk;
                    for (int index = 0; index < chunkLimit; index++) {
                        for (int i = 0; i < chunkLimit; i++) {
                            int radius = chunkLimit / 2;
                            Chunk centerChunk = arena.getCenter().getWorld().getChunkAt(
                                    currentChunk.getX() + index - radius, currentChunk.getZ() + i - radius);
                            Object[] arguments = new Object[] {plugin};
                            resolvedMethod.invoke(centerChunk, arguments);
                        }
                    }
                    SPDebugger.debug(arena.getName() + " should be kept loaded now");
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("keep-arenas-loaded failed for arena " + arena.getName()
                            + "! probably invalid world or center.");
                    failure.printStackTrace();
                }
            }
        }
    }
}
