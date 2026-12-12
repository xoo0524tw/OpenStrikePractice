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
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        Arena arena = this.findArenaAt(event.getLocation());
        if (arena == null) {
            return;
        }

        Fight fight = arena.getCurrentFight();
        if (fight != null) {
            this.trackEntity(arena.getName(), event.getEntity());
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity livingEntity = event.getEntity();
        for (Set<WeakReference<Entity>> weakReferences : this.trackedEntities.values()) {
            weakReferences.removeIf(weakReference -> {
                Entity entity = (Entity) weakReference.get();
                return entity == null || entity.equals(livingEntity);
            });
        }
    }

    public void trackEntity(String arenaName, Entity entity) {
        this.trackedEntities.computeIfAbsent(arenaName, ignoredKey -> new HashSet<>())
                .add(new WeakReference<>(entity));
    }

    public void removeEntities(String arenaName) {
        Set trackedEntities = this.trackedEntities.remove(arenaName);
        if (trackedEntities == null) {
            return;
        }

        for (WeakReference weakReference : (Iterable<WeakReference>) (trackedEntities)) {
            Entity entity = (Entity) weakReference.get();
            if (entity != null && entity.isValid()) {
                entity.remove();
            }
        }
    }

    private Arena findArenaAt(Location location) {
        if (!(location != null && location.getWorld() != null)) {
            return null;
        }

        for (Arena arena : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (arena instanceof DefaultArena) {
                DefaultArena defaultArena = (DefaultArena) arena;
                if (defaultArena.containsChunk(location.getChunk())) {
                    return arena;
                }
            }
        }
        return null;
    }
}
