package ga.strikepractice.fights.ranks;

public class Rank {
    private int minElo;
    private int maxElo;
    private String name;
    private String identifier;

    public Rank(String name, String identifier, int minElo, int maxElo) {
        this.name = name;
        this.identifier = identifier;
        this.minElo = minElo;
        this.maxElo = maxElo;
    }

    public String getIdentifier() {
        return this.identifier;
    }

    public int getMaxElo() {
        return this.maxElo;
    }

    public int getMinElo() {
        return this.minElo;
    }

    public String getName() {
        return this.name;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public void setMinElo(int minElo) {
        this.minElo = minElo;
    }

    public void setMaxElo(int maxElo) {
        this.maxElo = maxElo;
    }

    public void setName(String name) {
        this.name = name;
    }
}
