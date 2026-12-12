package ga.strikepractice.arena.reset;

import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.CachedBlockChange;

import java.util.Iterator;

public interface ArenaResetStrategy {
    void resetArena(Arena arena, Iterator<? extends CachedBlockChange> changeIterator,
            int blocksPerTick, Runnable runnable);

    void onFightStart(Arena arena);
}
