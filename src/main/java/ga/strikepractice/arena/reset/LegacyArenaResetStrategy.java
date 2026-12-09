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

    public LegacyArenaResetStrategy(StrikePractice var1) {
        this.plugin = var1;
    }

    @Override
    public void resetArena(
            Arena var1, Iterator<? extends CachedBlockChange> var2, int var3, Runnable var4) {
        boolean var5 =
                var1.getName().equals("brackets")
                        || var1.isFFA()
                        || var1.getCurrentFight() instanceof BestOfFight
                                && ((BestOfFight) var1.getCurrentFight()).isBreakTime();
        BukkitTask[] var6 = new BukkitTask[1];
        var6[0] =
                Bukkit.getScheduler()
                        .runTaskTimer(
                                this.plugin,
                                () -> this.resetChunked(var1, var2, var3, var5, var4, var6[0]),
                                1L,
                                1L);
    }

    private void resetChunked(
            Arena var1,
            Iterator<? extends CachedBlockChange> var2,
            int var3,
            boolean var4,
            Runnable var5,
            BukkitTask var6) {
        try {
            int var7 = 0;
            while (var2.hasNext()) {
                if (var7 >= var3) {
                    return;
                }
                CachedBlockChange var13 = (CachedBlockChange) var2.next();
                if (var13 != null) {
                    var7++;
                    var13.reset(var4);
                    Block var9 = var13.getLocation().getBlock();
                    var9.removeMetadata("StrikePracticePlacedInFight", this.plugin);
                    var9.removeMetadata(
                            "StrikePracticePlacedInFightNonBreakableBlock", this.plugin);
                }
            }
            var5.run();
            if (var6 != null) {
                var6.cancel();
            }
        } catch (Exception var12) {
            Bukkit.getLogger()
                    .warning(
                            "An error occurred while resetting "
                                    + var1.getName()
                                    + " arena. Resetting all at once, expect a little lag.");
            ErrorLogger.log("Legacy arena reset failed for " + var1.getName(), var12);
            long var8 = System.currentTimeMillis();
            var1.quickRollback();
            Bukkit.getLogger()
                    .warning(
                            "Quick reset (see above) took "
                                    + (System.currentTimeMillis() - var8)
                                    + " ms");
            for (Player var11 : Bukkit.getOnlinePlayers()) {
                if (PermissionsManager.hasPermission(var11, Permission.ADMIN)) {
                    var11.sendMessage(
                            ChatColor.RED
                                    + "Seems like something went wrong and failed to reset arena '"
                                    + var1.getName()
                                    + "'. Check console for errors.");
                }
            }
            var12.printStackTrace();
            var5.run();
            if (var6 != null) {
                var6.cancel();
            }
        }
    }

    @Override
    public void onFightStart(Arena var1) {}
}
