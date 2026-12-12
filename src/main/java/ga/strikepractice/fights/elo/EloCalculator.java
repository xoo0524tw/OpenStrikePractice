package ga.strikepractice.fights.elo;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.utils.SPDebugger;

@APIClass
public interface EloCalculator {
    void calculateElo(EloChanges eloChanges);

    static EloCalculator getEloCalculator() {
        return EloCalculator.Companion.instance;
    }

    static void setEloCalculator(EloCalculator eloCalculator) {
        EloCalculator.Companion.instance = eloCalculator;
    }

    static EloCalculator withModifier(EloCalculator eloCalculator, double modifier) {
        return eloChanges -> {
            eloCalculator.calculateElo(eloChanges);
            SPDebugger.debug(String.format("Calculating elo with modifier %f\nOld elo: %d/%d\nNew elo: %d/%d",
                    modifier, eloChanges.getWinnerOldElo(), eloChanges.getLoserOldElo(),
                    eloChanges.getWinnerNewElo(), eloChanges.getLoserNewElo()));
            eloChanges.setWinnerNewElo(
                    eloChanges.getWinnerOldElo() + (int) (eloChanges.getWinnerChange() * modifier));
            eloChanges.setLoserNewElo(eloChanges.getLoserOldElo() + (int) (eloChanges.getLoserChange() * modifier));
            SPDebugger.debug(String.format("New elo: %d/%d",
                    eloChanges.getWinnerNewElo(), eloChanges.getLoserNewElo()));
        };
    }

    class Companion {
        public static EloCalculator instance = new EloCalculator.DefaultEloCalculator();
    }

    @APIClass
    class DefaultEloCalculator implements EloCalculator {
        @Override
        public void calculateElo(EloChanges eloChanges) {
            int winnerOldElo = eloChanges.getWinnerOldElo();
            int loserOldElo = eloChanges.getLoserOldElo();
            int winnerElo = winnerOldElo;
            int loserElo = loserOldElo;
            if (winnerOldElo > loserOldElo) {
                int difference = winnerOldElo - loserOldElo;
                if (difference >= 101 && difference <= 200) {
                    winnerElo = winnerOldElo + 4;
                    loserElo = loserOldElo - 4;
                }
                if (difference > 200) {
                    winnerElo = winnerOldElo + 3;
                    loserElo = loserOldElo - 3;
                }
                if (difference >= 51 && difference <= 100) {
                    winnerElo = winnerOldElo + 6;
                    loserElo = loserOldElo - 6;
                }
                if (difference <= 50) {
                    winnerElo = winnerOldElo + 7;
                    loserElo = loserOldElo - 7;
                }
            }
            if (winnerOldElo == loserOldElo) {
                winnerElo = winnerOldElo + 8;
                loserElo = loserOldElo - 8;
            }
            if (loserOldElo > winnerOldElo) {
                int reverseDifference = loserOldElo - winnerOldElo;
                if (reverseDifference >= 101 && reverseDifference <= 150) {
                    loserElo = loserOldElo - 15;
                    winnerElo = winnerOldElo + 15;
                }
                if (reverseDifference >= 151 && reverseDifference <= 200) {
                    loserElo = loserOldElo - 17;
                    winnerElo = winnerOldElo + 17;
                }
                if (reverseDifference > 200) {
                    loserElo = loserOldElo - 21;
                    winnerElo = winnerOldElo + 21;
                }
                if (reverseDifference >= 51 && reverseDifference <= 100) {
                    loserElo = loserOldElo - 13;
                    winnerElo = winnerOldElo + 13;
                }
                if (reverseDifference <= 50) {
                    loserElo = loserOldElo - 10;
                    winnerElo = winnerOldElo + 10;
                }
            }
            loserElo = Math.max(loserElo, 0);
            winnerElo = Math.max(winnerElo, 0);
            eloChanges.setWinnerNewElo(winnerElo);
            eloChanges.setLoserNewElo(loserElo);
        }
    }
}
