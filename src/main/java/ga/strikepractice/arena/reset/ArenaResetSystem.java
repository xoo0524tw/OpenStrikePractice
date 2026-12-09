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

    public ArenaResetSystem(StrikePractice var1) {
        this.plugin = var1;
        this.legacyStrategy = new LegacyArenaResetStrategy(var1);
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
            Bukkit.getLogger()
                    .warning(
                            "FAWE reset is enabled but FastAsyncWorldEdit is not enabled. Falling back to legacy reset.");
        }
        Bukkit.getLogger().info("FAWE reset is disabled. Using legacy arena reset.");
        return false;
    }

    public static boolean isResetting(Arena var0) {
        return activeTasks.stream().anyMatch(var1 -> var1.arena.equals(var0));
    }

    public static int getTotalChangesPerTick() {
        return activeTasks.stream().mapToInt(var0 -> var0.changesPerTick).sum();
    }

    private void completeReset(ArenaResetSystem.ResetTask var1) {
        activeTasks.remove(var1);
        var1.onComplete.run();
    }

    public void scheduleReset(ArenaResetSystem.ResetTask var1) {
        activeTasks.add(var1);
        ArenaResetStrategy var2 = this.useFawe ? this.faweStrategy : this.legacyStrategy;
        var2.resetArena(
                var1.arena, var1.blockChanges, var1.changesPerTick, () -> this.completeReset(var1));
        if (activeTasks.size() > 200 && activeTasks.size() % 10 == 0) {
            String var3 =
                    "A possible bug detected: arena reset task has "
                            + activeTasks.size()
                            + " entries (concurrently resetting arenas).";
            Bukkit.getLogger().warning(var3);
            Bukkit.broadcast(var3, Permission.ADMIN.getNode());
        }
    }

    public static int getActiveResetCount() {
        return activeTasks.size();
    }

    public void onFightStart(DefaultArena var1) {
        ArenaResetStrategy var2 = this.useFawe ? this.faweStrategy : this.legacyStrategy;
        var2.onFightStart(var1);
    }

    public static class ResetTask {
        final Arena arena;
        final int changesPerTick;
        final Iterator<? extends CachedBlockChange> blockChanges;
        final Runnable onComplete;

        public ResetTask(
                Arena var1, int var2, Iterator<? extends CachedBlockChange> var3, Runnable var4) {
            this.arena = var1;
            this.changesPerTick = var2;
            this.blockChanges = var3;
            this.onComplete = var4;
        }
    }
}
