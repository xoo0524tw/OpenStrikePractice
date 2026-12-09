package ga.strikepractice.arena.reset;

import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.CachedBlockChange;

import java.util.Iterator;

public interface ArenaResetStrategy {

    void resetArena(
            Arena var1, Iterator<? extends CachedBlockChange> var2, int var3, Runnable var4);

    void onFightStart(Arena var1);
}
