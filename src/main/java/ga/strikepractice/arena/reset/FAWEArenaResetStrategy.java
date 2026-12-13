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
    private final FAWEArenaResetStrategy.RollbackQueue rollbackQueue = new FAWEArenaResetStrategy.RollbackQueue();

    public FAWEArenaResetStrategy(ArenaResetStrategy fallbackStrategy) {
        this.fallbackStrategy = fallbackStrategy;
    }

    @Override
    public void resetArena(Arena arena, Iterator<? extends CachedBlockChange> changeIterator,
            int blocksPerTick, Runnable runnable) {
        SPDebugger.debug("FAWE reset for arena " + arena.getName());
        Location corner1 = arena.getCorner1();
        Location corner2 = arena.getCorner2();
        StrikePractice plugin = StrikePractice.getInstance();
        if (corner1 != null && corner2 != null) {
            Clipboard clipboard = this.cachedClipboards.get(arena);
            if (clipboard == null) {
                Bukkit.getLogger().warning("FAWE arena reset failed: no cached copy found for arena "
                        + arena.getName());
                ErrorLogger.log("FAWE arena reset failed: no cached copy found for arena " + arena.getName());
                this.fallbackStrategy.resetArena(arena, changeIterator, blocksPerTick, runnable);
            } else if (plugin.getConfiguration().getBoolean("experimental-fawe-reset")) {
                Fight fight = arena.getCurrentFight();
                int resetTicks = fight instanceof BestOfFight && ((BestOfFight) fight).isBreakTime()
                        ? BestOf.getTicksBeforeNextRound() : Math.max(BestOf.getTicksBeforeNextRound() * 2, 100);
                Scheduler.runAsync(() -> FAWEUtils.createSlicedPasteTask(this.toWorldEditWorld(arena.getCenter()),
                        clipboard, clipboard.getMinimumPoint(), Math.toIntExact(resetTicks / 2L), regionBounds -> {
                    SPDebugger.debug(() -> "Ticking FAWE reset for arena " + arena.getName()
                            + " (" + regionBounds.getPastedLayers() + "/" + regionBounds.getTotalLayers()
                            + " layers, rate: " + blocksPerTick + " tick)");
                    if (regionBounds.isDone()) {
                        SPDebugger.debug("FAWE reset done for arena " + arena.getName());
                        Scheduler.runSync(runnable);
                    }
                }).runTaskTimer(StrikePractice.getInstance(), 0L, 2L));
            } else {
                Fight fight = arena.getCurrentFight();
                boolean isBestOfFight = fight instanceof BestOfFight && ((BestOfFight) fight).isBreakTime();
                if (!isBestOfFight && !plugin.getConfiguration().getBoolean("fawe-reset-no-queue")) {
                    this.rollbackQueue.enqueue(arena, runnable, () ->
                            this.fallbackStrategy.resetArena(arena, changeIterator, blocksPerTick, runnable));
                } else {
                    Scheduler.runAsync(() -> {
                        try {
                            EditSession editSession = this.createEditSession(arena);
                            try {
                                clipboard.paste(editSession, clipboard.getMinimumPoint(), true);
                            } catch (Throwable failure) {
                                if (editSession != null) {
                                    try {
                                        editSession.close();
                                    } catch (Throwable throwable) {
                                        if (throwable != failure) {
                                            failure.addSuppressed(throwable);
                                        }
                                    }
                                }
                                throw failure;
                            }
                            if (editSession != null) {
                                editSession.close();
                            }
                        } catch (Exception failure) {
                            Bukkit.getLogger().warning("Failed to reset arena " + arena.getName() + " with FAWE");
                            failure.printStackTrace();
                            ErrorLogger.log("Failed to reset arena " + arena.getName() + " with FAWE", failure);
                            Scheduler.runSync(() -> this.fallbackStrategy.resetArena(arena,
                                    changeIterator, blocksPerTick, runnable));
                            return;
                        }
                        SPDebugger.debug("FAWE reset done for arena " + arena.getName());
                        Scheduler.runSync(runnable);
                    });
                }
            }
        } else {
            Bukkit.getLogger().warning("FAWE arena reset failed: corners not set for arena " + arena.getName());
            ErrorLogger.log("FAWE arena reset failed: corners not set for arena " + arena.getName());
            this.fallbackStrategy.resetArena(arena, changeIterator, blocksPerTick, runnable);
        }
    }

    @Override
    public void onFightStart(Arena arena) {
        SPDebugger.debug("FAWE onFightStart for arena " + arena.getName());
        Location corner1 = arena.getCorner1();
        Location corner2 = arena.getCorner2();
        if (corner1 == null || corner2 == null) {
            Bukkit.getLogger().warning("FAWE arena reset failed: corners not set for arena " + arena.getName());
            ErrorLogger.log("FAWE arena reset failed on fight start: corners not set for arena " + arena.getName());
            this.fallbackStrategy.onFightStart(arena);
        } else if (this.cachedClipboards.containsKey(arena)) {
            SPDebugger.debug("Already have cached FAWE copy of arena " + arena.getName());
        } else {
            World world = this.toWorldEditWorld(arena.getCenter());
            CuboidRegion cuboidRegion =
                    new CuboidRegion(world, this.toBlockVector(corner1), this.toBlockVector(corner2));
            Scheduler.runAsync(() -> {
                try {
                    EditSession editSession = this.createEditSession(world);
                    try {
                        BlockArrayClipboard blockArrayClipboard = new BlockArrayClipboard(cuboidRegion);
                        ForwardExtentCopy forwardExtentCopy = new ForwardExtentCopy(editSession,
                                cuboidRegion, blockArrayClipboard, cuboidRegion.getMinimumPoint());
                        Operations.complete(forwardExtentCopy);
                        this.cachedClipboards.put(arena, blockArrayClipboard);
                        SPDebugger.debug("Cached copy of arena " + arena.getName() + " for FAWE reset");
                    } catch (Throwable failure) {
                        if (editSession != null) {
                            try {
                                editSession.close();
                            } catch (Throwable throwable) {
                                if (throwable != failure) {
                                    failure.addSuppressed(throwable);
                                }
                            }
                        }
                        throw failure;
                    }
                    if (editSession != null) {
                        editSession.close();
                    }
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("Failed to copy arena " + arena.getName() + " for FAWE reset");
                    failure.printStackTrace();
                    ErrorLogger.log("Failed to copy arena " + arena.getName() + " for FAWE reset", failure);
                    this.fallbackStrategy.onFightStart(arena);
                }
            });
        }
    }

    private EditSession createEditSession(Arena arena) {
        return this.createEditSession(this.toWorldEditWorld(arena.getCenter()));
    }

    private EditSession createEditSession(World world) {
        return WorldEdit.getInstance().newEditSessionBuilder().world(world)
                .allowedRegionsEverywhere().fastMode(true).changeSetNull().limitUnlimited().build();
    }

    private World toWorldEditWorld(Location location) {
        return new BukkitWorld(location.getWorld());
    }

    private BlockVector3 toBlockVector(Location location) {
        return BlockVector3.at(location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    private class RollbackQueue {
        private static final long DELAY_TICKS = 5L;
        private final Queue<FAWEArenaResetStrategy.RollbackQueue.RollbackRequest> queue =
                new ConcurrentLinkedQueue<>();
        private final AtomicBoolean processing = new AtomicBoolean(false);

        private RollbackQueue() {}

        public void enqueue(Arena arena, Runnable runnable, Runnable callback) {
            this.queue.add(new FAWEArenaResetStrategy.RollbackQueue.RollbackRequest(arena, runnable, callback));
            this.startProcessing();
        }

        private void startProcessing() {
            if (this.processing.compareAndSet(false, true)) {
                this.processNext();
            }
        }

        private void processNext() {
            FAWEArenaResetStrategy.RollbackQueue.RollbackRequest rollbackRequest = this.queue.poll();
            if (rollbackRequest == null) {
                this.processing.set(false);
            } else {
                SPDebugger.debug("FAWEResetQueue processing arena " + rollbackRequest.arena.getName()
                        + " (" + this.queue.size() + " remaining)");
                Clipboard clipboard = FAWEArenaResetStrategy.this.cachedClipboards.get(rollbackRequest.arena);
                if (clipboard == null) {
                    Bukkit.getLogger().warning("FAWEResetQueue: no cached clipboard for arena "
                            + rollbackRequest.arena.getName() + ", falling back");
                    ErrorLogger.log("FAWEResetQueue: no cached clipboard for arena "
                            + rollbackRequest.arena.getName());
                    Scheduler.runSync(() -> {
                        rollbackRequest.onFallback.run();
                        this.scheduleNext();
                    });
                } else {
                    Scheduler.runAsync(() -> {
                        try {
                            EditSession editSession = WorldEdit.getInstance().newEditSessionBuilder()
                                    .world(new BukkitWorld(rollbackRequest.arena.getCenter()
                                    .getWorld())).allowedRegionsEverywhere()
                                    .fastMode(true).changeSetNull().limitUnlimited().build();
                            try {
                                clipboard.paste(editSession, clipboard.getMinimumPoint(), true);
                            } catch (Throwable failure) {
                                if (editSession != null) {
                                    try {
                                        editSession.close();
                                    } catch (Throwable throwable) {
                                        if (throwable != failure) {
                                            failure.addSuppressed(throwable);
                                        }
                                    }
                                }
                                throw failure;
                            }
                            if (editSession != null) {
                                editSession.close();
                            }
                        } catch (Exception failure) {
                            Bukkit.getLogger().warning("FAWEResetQueue failed to reset arena "
                                    + rollbackRequest.arena.getName());
                            failure.printStackTrace();
                            ErrorLogger.log("FAWEResetQueue failed to reset arena "
                                    + rollbackRequest.arena.getName(), failure);
                            Scheduler.runSync(() -> {
                                rollbackRequest.onFallback.run();
                                this.scheduleNext();
                            });
                            return;
                        }
                        SPDebugger.debug("FAWEResetQueue done for arena " + rollbackRequest.arena.getName());
                        Scheduler.runSync(() -> {
                            rollbackRequest.onComplete.run();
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

            RollbackRequest(Arena arena, Runnable onComplete, Runnable onFallback) {
                this.arena = arena;
                this.onComplete = onComplete;
                this.onFallback = onFallback;
            }
        }
    }
}
