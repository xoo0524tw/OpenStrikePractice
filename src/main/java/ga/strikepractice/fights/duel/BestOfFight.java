package ga.strikepractice.fights.duel;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;

@APIClass
public interface BestOfFight extends Fight {
    BestOf getBestOf();

    void setBestOf(BestOf bestOf);

    boolean isBreakTime();
}
