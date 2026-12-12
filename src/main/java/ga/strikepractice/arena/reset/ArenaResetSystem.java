package ga.strikepractice.arena.reset;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.CachedBlockChange;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.permissions.Permission;

import org.bukkit.Bukkit;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ArenaResetSystem {
    private static final Set<ArenaResetSystem.ResetTask> activeTasks =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final StrikePractice plugin;
    private final ArenaResetStrategy legacyStrategy;
    private final ArenaResetStrategy faweStrategy;
    private final boolean useFawe;

    public ArenaResetSystem(StrikePractice plugin) {
        this.plugin = plugin;
        this.legacyStrategy = new LegacyArenaResetStrategy(plugin);
        this.useFawe = this.detectFawe();
        this.faweStrategy = this.useFawe ? new FAWEArenaResetStrategy(this.legacyStrategy) : null;
    }

    public boolean isUseFawe() {
        return this.useFawe;
    }

    private boolean detectFawe() {
        if (this.plugin.getConfiguration().getBoolean("use-fawe-reset")) {
            if (Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit")) {
                return true;
            }
            Bukkit.getLogger().warning(
                    "FAWE reset is enabled but FastAsyncWorldEdit is not enabled. Falling back to legacy reset.");
        }
        Bukkit.getLogger().info("FAWE reset is disabled. Using legacy arena reset.");
        return false;
    }

    public static boolean isResetting(Arena arena) {
        return activeTasks.stream().anyMatch(resetTask -> resetTask.arena.equals(arena));
    }

    public static int getTotalChangesPerTick() {
        return activeTasks.stream().mapToInt(resetTask -> resetTask.changesPerTick).sum();
    }

    private void completeReset(ArenaResetSystem.ResetTask resetTask) {
        activeTasks.remove(resetTask);
        resetTask.onComplete.run();
    }

    public void scheduleReset(ArenaResetSystem.ResetTask resetTask) {
        activeTasks.add(resetTask);
        ArenaResetStrategy arenaResetStrategy = this.useFawe ? this.faweStrategy : this.legacyStrategy;
        arenaResetStrategy.resetArena(resetTask.arena, resetTask.blockChanges,
                resetTask.changesPerTick, () -> this.completeReset(resetTask));
        if (!(activeTasks.size() > 200 && activeTasks.size() % 10 == 0)) {
            return;
        }

        String warning = "A possible bug detected: arena reset task has " + activeTasks.size()
                + " entries (concurrently resetting arenas).";
        Bukkit.getLogger().warning(warning);
        Bukkit.broadcast(warning, Permission.ADMIN.getNode());
    }

    public static int getActiveResetCount() {
        return activeTasks.size();
    }

    public void onFightStart(DefaultArena defaultArena) {
        ArenaResetStrategy arenaResetStrategy = this.useFawe ? this.faweStrategy : this.legacyStrategy;
        arenaResetStrategy.onFightStart(defaultArena);
    }

    public static class ResetTask {
        final Arena arena;
        final int changesPerTick;
        final Iterator<? extends CachedBlockChange> blockChanges;
        final Runnable onComplete;

        public ResetTask(Arena arena, int changesPerTick, Iterator<? extends CachedBlockChange> blockChanges,
                Runnable onComplete) {
            this.arena = arena;
            this.changesPerTick = changesPerTick;
            this.blockChanges = blockChanges;
            this.onComplete = onComplete;
        }
    }
}
