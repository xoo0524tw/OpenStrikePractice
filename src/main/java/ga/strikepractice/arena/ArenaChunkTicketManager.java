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

    private final ConcurrentHashMap<String, Set<ChunkKey>> pendingArenaChunks =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<ChunkKey, Set<String>> pendingChunkArenas =
            new ConcurrentHashMap<>();

    private final StrikePractice plugin;

    private final boolean enabled;

    public ArenaChunkTicketManager(StrikePractice var1) {
        this.plugin = var1;
        this.enabled =
                VersionUtil.isOrOver(1, 15, 0)
                        && !var1.getConfiguration().getBoolean("keep-arenas-loaded");
    }

    public void addTickets(String var1, Set<ChunkKey> var2) {
        if (this.enabled) {
            HashSet var3 = new HashSet();
            HashSet var4 = new HashSet();
            for (ChunkKey var6 : var2) {
                Chunk var7 = var6.getChunkIfLoaded();
                if (var7 != null) {
                    var4.add(var7);
                } else {
                    var3.add(var6);
                    this.pendingChunkArenas
                            .computeIfAbsent(var6, var0 -> ConcurrentHashMap.newKeySet())
                            .add(var1);
                }
            }
            if (!var4.isEmpty()) {
                WorldTools.addChunkTickets(var4, this.plugin);
                var4.clear();
            }
            if (!var3.isEmpty()) {
                this.pendingArenaChunks.put(var1, var3);
            }
        }
    }

    public void removeTickets(String var1, Set<ChunkKey> var2) {
        if (this.enabled) {
            Set var3 = this.pendingArenaChunks.remove(var1);
            if (var3 != null) {
                for (ChunkKey var5 : (Iterable<ChunkKey>) (var3)) {
                    Set var6 = this.pendingChunkArenas.get(var5);
                    if (var6 != null) {
                        var6.remove(var1);
                        if (var6.isEmpty()) {
                            this.pendingChunkArenas.remove(var5);
                        }
                    }
                }
            }
            HashSet var8 = new HashSet();
            for (ChunkKey var10 : var2) {
                Chunk var7 = var10.getChunkIfLoaded();
                if (var7 != null) {
                    var8.add(var7);
                }
            }
            if (!var8.isEmpty()) {
                WorldTools.removeChunkTickets(var8, this.plugin);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent var1) {
        if (this.enabled) {
            Chunk var2 = var1.getChunk();
            ChunkKey var3 = new ChunkKey(var2);
            Set var4 = this.pendingChunkArenas.remove(var3);
            if (var4 != null) {
                for (String var6 : (Iterable<String>) (var4)) {
                    Set var7 = this.pendingArenaChunks.get(var6);
                    if (var7 != null) {
                        var7.remove(var3);
                        if (var7.isEmpty()) {
                            this.pendingArenaChunks.remove(var6);
                        }
                    }
                    WorldTools.addChunkTicket(var2, this.plugin);
                }
            }
        }
    }
}
