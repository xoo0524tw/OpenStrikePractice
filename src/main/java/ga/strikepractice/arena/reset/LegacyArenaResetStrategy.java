package ga.strikepractice.arena.reset;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.CachedBlockChange;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.ErrorLogger;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Iterator;

public class LegacyArenaResetStrategy implements ArenaResetStrategy {
    private final StrikePractice plugin;

    public LegacyArenaResetStrategy(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @Override
    public void resetArena(Arena arena, Iterator<? extends CachedBlockChange> changeIterator,
            int blocksPerTick, Runnable runnable) {
        boolean isBestOfFight = arena.getName().equals("brackets")
                || arena.isFFA() || arena.getCurrentFight() instanceof BestOfFight
                && ((BestOfFight) arena.getCurrentFight()).isBreakTime();
        BukkitTask[] bukkitTasks = new BukkitTask[1];
        bukkitTasks[0] = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> this.resetChunked(arena,
                changeIterator, blocksPerTick, isBestOfFight, runnable, bukkitTasks[0]), 1L,
        1L);
    }

    private void resetChunked(Arena arena, Iterator<? extends CachedBlockChange> changeIterator,
            int blocksPerTick, boolean useBukkit, Runnable runnable, BukkitTask bukkitTask) {
        try {
            int count = 0;
            while (changeIterator.hasNext()) {
                if (count >= blocksPerTick) {
                    return;
                }
                CachedBlockChange cachedBlockChange = (CachedBlockChange) changeIterator.next();
                if (cachedBlockChange != null) {
                    count++;
                    cachedBlockChange.reset(useBukkit);
                    Block block = cachedBlockChange.getLocation().getBlock();
                    block.removeMetadata("StrikePracticePlacedInFight", this.plugin);
                    block.removeMetadata("StrikePracticePlacedInFightNonBreakableBlock", this.plugin);
                }
            }
            runnable.run();
            if (bukkitTask != null) {
                bukkitTask.cancel();
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("An error occurred while resetting " + arena.getName()
                    + " arena. Resetting all at once, expect a little lag.");
            ErrorLogger.log("Legacy arena reset failed for " + arena.getName(), failure);
            long now = System.currentTimeMillis();
            arena.quickRollback();
            Bukkit.getLogger().warning("Quick reset (see above) took " + (System.currentTimeMillis() - now)
                    + " ms");
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (PermissionsManager.hasPermission(onlinePlayer, Permission.ADMIN)) {
                    onlinePlayer.sendMessage(ChatColor.RED
                            + "Seems like something went wrong and failed to reset arena '" + arena.getName()
                            + "'. Check console for errors.");
                }
            }
            failure.printStackTrace();
            runnable.run();
            if (bukkitTask != null) {
                bukkitTask.cancel();
            }
        }
    }

    @Override
    public void onFightStart(Arena arena) {}
}
