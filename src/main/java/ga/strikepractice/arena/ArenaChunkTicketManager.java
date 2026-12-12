package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.tools.WorldTools;
import ga.strikepractice.utils.VersionUtil;
import ga.strikepractice.utils.world.ChunkKey;

import org.bukkit.Chunk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ArenaChunkTicketManager implements Listener {
    private final ConcurrentHashMap<String, Set<ChunkKey>> pendingArenaChunks = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<ChunkKey, Set<String>> pendingChunkArenas = new ConcurrentHashMap<>();

    private final StrikePractice plugin;
    private final boolean enabled;

    public ArenaChunkTicketManager(StrikePractice plugin) {
        this.plugin = plugin;
        this.enabled = VersionUtil.isOrOver(1, 15, 0)
                && !plugin.getConfiguration().getBoolean("keep-arenas-loaded");
    }

    public void addTickets(String arenaName, Set<ChunkKey> chunkKeys) {
        if (!this.enabled) {
            return;
        }

        HashSet<ChunkKey> pendingChunks = new HashSet<>();
        HashSet<Chunk> tickets = new HashSet<>();
        for (ChunkKey chunkKey : chunkKeys) {
            Chunk chunk = chunkKey.getChunkIfLoaded();
            if (chunk != null) {
                tickets.add(chunk);
            } else {
                pendingChunks.add(chunkKey);
                this.pendingChunkArenas.computeIfAbsent(
                        chunkKey, candidateChunkKey -> ConcurrentHashMap.newKeySet()).add(arenaName);
            }
        }
        if (!tickets.isEmpty()) {
            WorldTools.addChunkTickets(tickets, this.plugin);
            tickets.clear();
        }
        if (!pendingChunks.isEmpty()) {
            this.pendingArenaChunks.put(arenaName, pendingChunks);
        }
    }

    public void removeTickets(String arenaName, Set<ChunkKey> chunkKeys) {
        if (!this.enabled) {
            return;
        }

        Set<ChunkKey> members = this.pendingArenaChunks.remove(arenaName);
        if (members != null) {
            for (ChunkKey chunkKey : (Iterable<ChunkKey>) (members)) {
                Set<String> pendingArenas = this.pendingChunkArenas.get(chunkKey);
                if (pendingArenas != null) {
                    pendingArenas.remove(arenaName);
                    if (pendingArenas.isEmpty()) {
                        this.pendingChunkArenas.remove(chunkKey);
                    }
                }
            }
        }
        HashSet<Chunk> tickets = new HashSet<>();
        for (ChunkKey chunkKey : chunkKeys) {
            Chunk chunk = chunkKey.getChunkIfLoaded();
            if (chunk != null) {
                tickets.add(chunk);
            }
        }
        if (!tickets.isEmpty()) {
            WorldTools.removeChunkTickets(tickets, this.plugin);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!this.enabled) {
            return;
        }

        Chunk chunk = event.getChunk();
        ChunkKey chunkKey = new ChunkKey(chunk);
        Set<String> members = this.pendingChunkArenas.remove(chunkKey);
        if (members == null) {
            return;
        }

        for (String arenaName : (Iterable<String>) (members)) {
            Set<ChunkKey> pendingChunks = this.pendingArenaChunks.get(arenaName);
            if (pendingChunks != null) {
                pendingChunks.remove(chunkKey);
                if (pendingChunks.isEmpty()) {
                    this.pendingArenaChunks.remove(arenaName);
                }
            }
            WorldTools.addChunkTicket(chunk, this.plugin);
        }
    }
}
