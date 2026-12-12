package ga.strikepractice.fights.elo;

import ga.strikepractice.api.APIClass;

@APIClass
public class EloChanges {
    private final int winnerOldElo;
    private final int loserOldElo;
    private int winnerNewElo;
    private int loserNewElo;

    public EloChanges(int winnerOldElo, int loserOldElo, int winnerNewElo, int loserNewElo) {
        this.winnerOldElo = winnerOldElo;
        this.loserOldElo = loserOldElo;
        this.winnerNewElo = winnerNewElo;
        this.loserNewElo = loserNewElo;
    }

    public int getWinnerChange() {
        return this.winnerNewElo - this.winnerOldElo;
    }

    public int getLoserChange() {
        return this.loserNewElo - this.loserOldElo;
    }

    public int getLoserNewElo() {
        return this.loserNewElo;
    }

    public int getLoserOldElo() {
        return this.loserOldElo;
    }

    public int getWinnerNewElo() {
        return this.winnerNewElo;
    }

    public int getWinnerOldElo() {
        return this.winnerOldElo;
    }

    public void setLoserNewElo(int loserNewElo) {
        this.loserNewElo = loserNewElo;
    }

    public void setWinnerNewElo(int winnerNewElo) {
        this.winnerNewElo = winnerNewElo;
    }
}
