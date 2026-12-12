package ga.strikepractice.examples;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.StrikePracticeAPI;
import ga.strikepractice.fights.elo.EloCalculator;

public class EloCalculatorExample {
    private void registerCustomCalculator() {
        StrikePracticeAPI strikePracticeAPI = StrikePractice.getAPI();
        strikePracticeAPI.setEloCalculator(eloChanges -> {
            int loserOldElo = eloChanges.getWinnerOldElo() - eloChanges.getLoserOldElo();
            if (loserOldElo > 20) {
                eloChanges.setLoserNewElo(eloChanges.getLoserOldElo() - 20);
                eloChanges.setWinnerNewElo(eloChanges.getWinnerOldElo() + 20);
            } else if (loserOldElo > 10) {
                eloChanges.setLoserNewElo(eloChanges.getLoserOldElo() - 50);
                eloChanges.setWinnerNewElo(eloChanges.getWinnerOldElo() + 50);
            } else {
                eloChanges.setLoserNewElo(eloChanges.getLoserOldElo() - 100);
                eloChanges.setWinnerNewElo(eloChanges.getWinnerOldElo() + 100);
            }
        });
    }

    private void registerModifiedCalculator() {
        StrikePracticeAPI strikePracticeAPI = StrikePractice.getAPI();
        EloCalculator eloCalculator = strikePracticeAPI.getEloCalculator();
        strikePracticeAPI.setEloCalculator(eloChanges -> {
            eloCalculator.calculateElo(eloChanges);
            eloChanges.setWinnerNewElo(eloChanges.getWinnerNewElo() * 2);
            eloChanges.setLoserNewElo(eloChanges.getLoserNewElo() * 2);
        });
    }
}
