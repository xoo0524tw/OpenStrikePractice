package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.Fight;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ArenaEntityTracker implements Listener {

    private final Map<String, Set<WeakReference<Entity>>> trackedEntities = new HashMap<>();

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent var1) {
        Arena var2 = this.findArenaAt(var1.getLocation());
        if (var2 != null) {
            Fight var3 = var2.getCurrentFight();
            if (var3 != null) {
                this.trackEntity(var2.getName(), var1.getEntity());
            }
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent var1) {
        LivingEntity var2 = var1.getEntity();
        for (Set<WeakReference<Entity>> var4 : this.trackedEntities.values()) {
            var4.removeIf(
                    var1x -> {
                        Entity var2x = (Entity) var1x.get();
                        return var2x == null || var2x.equals(var2);
                    });
        }
    }

    public void trackEntity(String var1, Entity var2) {
        this.trackedEntities
                .computeIfAbsent(var1, var0 -> new HashSet<>())
                .add(new WeakReference<>(var2));
    }

    public void removeEntities(String var1) {
        Set var2 = this.trackedEntities.remove(var1);
        if (var2 != null) {
            for (WeakReference var4 : (Iterable<WeakReference>) (var2)) {
                Entity var5 = (Entity) var4.get();
                if (var5 != null && var5.isValid()) {
                    var5.remove();
                }
            }
        }
    }

    private Arena findArenaAt(Location var1) {
        if (var1 != null && var1.getWorld() != null) {
            for (Arena var3 : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if (var3 instanceof DefaultArena) {
                    DefaultArena var4 = (DefaultArena) var3;
                    if (var4.containsChunk(var1.getChunk())) {
                        return var3;
                    }
                }
            }
            return null;
        } else {
            return null;
        }
    }
}
