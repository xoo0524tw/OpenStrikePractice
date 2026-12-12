package ga.strikepractice.fights.queue;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;

@APIClass
public interface QueueRunnable extends Runnable {
    int getCurrentElo();

    int getRange();

    BattleKit getKit();

    void setRange(int range);

    boolean isAnyone();

    void setAnyone(boolean anyone);

    int getCounter();

    void setCounter(int counter);

    boolean isValidQueue();

    int getFromRange();

    int getToRange();
}
