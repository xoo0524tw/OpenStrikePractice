package ga.strikepractice.fights.duel;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;

@APIClass
public interface BestOfFight extends Fight {

    BestOf getBestOf();

    void setBestOf(BestOf var1);

    boolean isBreakTime();
}
