package ga.strikepractice.fights.ranks;

public class Rank {

    private int minElo;

    private int maxElo;

    private String name;

    private String identifier;

    public Rank(String var1, String var2, int var3, int var4) {
        this.name = var1;
        this.identifier = var2;
        this.minElo = var3;
        this.maxElo = var4;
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

    public void setIdentifier(String var1) {
        this.identifier = var1;
    }

    public void setMinElo(int var1) {
        this.minElo = var1;
    }

    public void setMaxElo(int var1) {
        this.maxElo = var1;
    }

    public void setName(String var1) {
        this.name = var1;
    }
}
