package ga.strikepractice.arena.reset;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitWorld;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.World;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.CachedBlockChange;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.utils.ErrorLogger;
import ga.strikepractice.utils.FAWEUtils;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.util.Iterator;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class FAWEArenaResetStrategy implements ArenaResetStrategy {
    private final Map<Arena, Clipboard> cachedClipboards = new ConcurrentHashMap<>();
    private final ArenaResetStrategy fallbackStrategy;
    private final FAWEArenaResetStrategy.RollbackQueue rollbackQueue =
            new FAWEArenaResetStrategy.RollbackQueue();

    public FAWEArenaResetStrategy(ArenaResetStrategy var1) {
        this.fallbackStrategy = var1;
    }

    @Override
    public void resetArena(
            Arena var1, Iterator<? extends CachedBlockChange> var2, int var3, Runnable var4) {
        SPDebugger.debug("FAWE reset for arena " + var1.getName());
        Location var5 = var1.getCorner1();
        Location var6 = var1.getCorner2();
        StrikePractice var7 = StrikePractice.getInstance();
        if (var5 != null && var6 != null) {
            Clipboard var8 = this.cachedClipboards.get(var1);
            if (var8 == null) {
                Bukkit.getLogger()
                        .warning(
                                "FAWE arena reset failed: no cached copy found for arena "
                                        + var1.getName());
                ErrorLogger.log(
                        "FAWE arena reset failed: no cached copy found for arena "
                                + var1.getName());
                this.fallbackStrategy.resetArena(var1, var2, var3, var4);
            } else if (var7.getConfiguration().getBoolean("experimental-fawe-reset")) {
                Fight var9 = var1.getCurrentFight();
                long var10 = 2L;
                int var12 =
                        var9 instanceof BestOfFight && ((BestOfFight) var9).isBreakTime()
                                ? BestOf.getTicksBeforeNextRound()
                                : Math.max(BestOf.getTicksBeforeNextRound() * 2, 100);
                Scheduler.runAsync(
                        () ->
                                FAWEUtils.createSlicedPasteTask(
                                                this.toWorldEditWorld(var1.getCenter()),
                                                var8,
                                                var8.getMinimumPoint(),
                                                Math.toIntExact(var12 / 2L),
                                                var3xx -> {
                                                    SPDebugger.debug(
                                                            () ->
                                                                    "Ticking FAWE reset for arena "
                                                                            + var1.getName()
                                                                            + " ("
                                                                            + var3xx
                                                                                    .getPastedLayers()
                                                                            + "/"
                                                                            + var3xx
                                                                                    .getTotalLayers()
                                                                            + " layers, rate: "
                                                                            + var3
                                                                            + " tick)");
                                                    if (var3xx.isDone()) {
                                                        SPDebugger.debug(
                                                                "FAWE reset done for arena "
                                                                        + var1.getName());
                                                        Scheduler.runSync(var4);
                                                    }
                                                })
                                        .runTaskTimer(StrikePractice.getInstance(), 0L, 2L));
            } else {
                Fight var13 = var1.getCurrentFight();
                boolean var14 = var13 instanceof BestOfFight && ((BestOfFight) var13).isBreakTime();
                if (!var14 && !var7.getConfiguration().getBoolean("fawe-reset-no-queue")) {
                    this.rollbackQueue.enqueue(
                            var1,
                            var4,
                            () -> this.fallbackStrategy.resetArena(var1, var2, var3, var4));
                } else {
                    Scheduler.runAsync(
                            () -> {
                                try {
                                    EditSession var6x = this.createEditSession(var1);
                                    try {
                                        var8.paste(var6x, var8.getMinimumPoint(), true);
                                    } catch (Throwable var10x) {
                                        if (var6x != null) {
                                            try {
                                                var6x.close();
                                            } catch (Throwable var9x) {
                                                var10x.addSuppressed(var9x);
                                            }
                                        }
                                        throw var10x;
                                    }
                                    if (var6x != null) {
                                        var6x.close();
                                    }
                                } catch (Exception var11) {
                                    Bukkit.getLogger()
                                            .warning(
                                                    "Failed to reset arena "
                                                            + var1.getName()
                                                            + " with FAWE");
                                    var11.printStackTrace();
                                    ErrorLogger.log(
                                            "Failed to reset arena "
                                                    + var1.getName()
                                                    + " with FAWE",
                                            var11);
                                    Scheduler.runSync(
                                            () ->
                                                    this.fallbackStrategy.resetArena(
                                                            var1, var2, var3, var4));
                                    return;
                                }
                                SPDebugger.debug("FAWE reset done for arena " + var1.getName());
                                Scheduler.runSync(var4);
                            });
                }
            }
        } else {
            Bukkit.getLogger()
                    .warning(
                            "FAWE arena reset failed: corners not set for arena " + var1.getName());
            ErrorLogger.log("FAWE arena reset failed: corners not set for arena " + var1.getName());
            this.fallbackStrategy.resetArena(var1, var2, var3, var4);
        }
    }

    @Override
    public void onFightStart(Arena var1) {
        SPDebugger.debug("FAWE onFightStart for arena " + var1.getName());
        Location var2 = var1.getCorner1();
        Location var3 = var1.getCorner2();
        if (var2 == null || var3 == null) {
            Bukkit.getLogger()
                    .warning(
                            "FAWE arena reset failed: corners not set for arena " + var1.getName());
            ErrorLogger.log(
                    "FAWE arena reset failed on fight start: corners not set for arena "
                            + var1.getName());
            this.fallbackStrategy.onFightStart(var1);
        } else if (this.cachedClipboards.containsKey(var1)) {
            SPDebugger.debug("Already have cached FAWE copy of arena " + var1.getName());
        } else {
            World var4 = this.toWorldEditWorld(var1.getCenter());
            CuboidRegion var5 =
                    new CuboidRegion(var4, this.toBlockVector(var2), this.toBlockVector(var3));
            Scheduler.runAsync(
                    () -> {
                        try {
                            EditSession var4x = this.createEditSession(var4);
                            try {
                                BlockArrayClipboard var5x = new BlockArrayClipboard(var5);
                                ForwardExtentCopy var6 =
                                        new ForwardExtentCopy(
                                                var4x, var5, var5x, var5.getMinimumPoint());
                                Operations.complete(var6);
                                this.cachedClipboards.put(var1, var5x);
                                SPDebugger.debug(
                                        "Cached copy of arena "
                                                + var1.getName()
                                                + " for FAWE reset");
                            } catch (Throwable var8) {
                                if (var4x != null) {
                                    try {
                                        var4x.close();
                                    } catch (Throwable var7) {
                                        var8.addSuppressed(var7);
                                    }
                                }
                                throw var8;
                            }
                            if (var4x != null) {
                                var4x.close();
                            }
                        } catch (Exception var9) {
                            Bukkit.getLogger()
                                    .warning(
                                            "Failed to copy arena "
                                                    + var1.getName()
                                                    + " for FAWE reset");
                            var9.printStackTrace();
                            ErrorLogger.log(
                                    "Failed to copy arena " + var1.getName() + " for FAWE reset",
                                    var9);
                            this.fallbackStrategy.onFightStart(var1);
                        }
                    });
        }
    }

    private EditSession createEditSession(Arena var1) {
        return this.createEditSession(this.toWorldEditWorld(var1.getCenter()));
    }

    private EditSession createEditSession(World var1) {
        return WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(var1)
                .allowedRegionsEverywhere()
                .fastMode(true)
                .changeSetNull()
                .limitUnlimited()
                .build();
    }

    private World toWorldEditWorld(Location var1) {
        return new BukkitWorld(var1.getWorld());
    }

    private BlockVector3 toBlockVector(Location var1) {
        return BlockVector3.at(var1.getBlockX(), var1.getBlockY(), var1.getBlockZ());
    }

    private class RollbackQueue {
        private static final long DELAY_TICKS = 5L;
        private final Queue<FAWEArenaResetStrategy.RollbackQueue.RollbackRequest> queue =
                new ConcurrentLinkedQueue<>();
        private final AtomicBoolean processing = new AtomicBoolean(false);

        private RollbackQueue() {}

        public void enqueue(Arena var1, Runnable var2, Runnable var3) {
            this.queue.add(
                    new FAWEArenaResetStrategy.RollbackQueue.RollbackRequest(var1, var2, var3));
            this.startProcessing();
        }

        private void startProcessing() {
            if (this.processing.compareAndSet(false, true)) {
                this.processNext();
            }
        }

        private void processNext() {
            FAWEArenaResetStrategy.RollbackQueue.RollbackRequest var1 = this.queue.poll();
            if (var1 == null) {
                this.processing.set(false);
            } else {
                SPDebugger.debug(
                        "FAWEResetQueue processing arena "
                                + var1.arena.getName()
                                + " ("
                                + this.queue.size()
                                + " remaining)");
                Clipboard var2 = FAWEArenaResetStrategy.this.cachedClipboards.get(var1.arena);
                if (var2 == null) {
                    Bukkit.getLogger()
                            .warning(
                                    "FAWEResetQueue: no cached clipboard for arena "
                                            + var1.arena.getName()
                                            + ", falling back");
                    ErrorLogger.log(
                            "FAWEResetQueue: no cached clipboard for arena "
                                    + var1.arena.getName());
                    Scheduler.runSync(
                            () -> {
                                var1.onFallback.run();
                                this.scheduleNext();
                            });
                } else {
                    Scheduler.runAsync(
                            () -> {
                                try {
                                    EditSession var3 =
                                            WorldEdit.getInstance()
                                                    .newEditSessionBuilder()
                                                    .world(
                                                            new BukkitWorld(
                                                                    var1.arena
                                                                            .getCenter()
                                                                            .getWorld()))
                                                    .allowedRegionsEverywhere()
                                                    .fastMode(true)
                                                    .changeSetNull()
                                                    .limitUnlimited()
                                                    .build();
                                    try {
                                        var2.paste(var3, var2.getMinimumPoint(), true);
                                    } catch (Throwable var7) {
                                        if (var3 != null) {
                                            try {
                                                var3.close();
                                            } catch (Throwable var6) {
                                                var7.addSuppressed(var6);
                                            }
                                        }
                                        throw var7;
                                    }
                                    if (var3 != null) {
                                        var3.close();
                                    }
                                } catch (Exception var8) {
                                    Bukkit.getLogger()
                                            .warning(
                                                    "FAWEResetQueue failed to reset arena "
                                                            + var1.arena.getName());
                                    var8.printStackTrace();
                                    ErrorLogger.log(
                                            "FAWEResetQueue failed to reset arena "
                                                    + var1.arena.getName(),
                                            var8);
                                    Scheduler.runSync(
                                            () -> {
                                                var1.onFallback.run();
                                                this.scheduleNext();
                                            });
                                    return;
                                }
                                SPDebugger.debug(
                                        "FAWEResetQueue done for arena " + var1.arena.getName());
                                Scheduler.runSync(
                                        () -> {
                                            var1.onComplete.run();
                                            this.scheduleNext();
                                        });
                            });
                }
            }
        }

        private void scheduleNext() {
            if (this.queue.isEmpty()) {
                this.processing.set(false);
            } else {
                Scheduler.runLater(this::processNext, 5L);
            }
        }

        private class RollbackRequest {
            final Arena arena;
            final Runnable onComplete;
            final Runnable onFallback;

            RollbackRequest(Arena var2, Runnable var3, Runnable var4) {
                this.arena = var2;
                this.onComplete = var3;
                this.onFallback = var4;
            }
        }
    }
}
