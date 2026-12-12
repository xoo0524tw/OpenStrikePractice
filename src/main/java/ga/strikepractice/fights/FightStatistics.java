package ga.strikepractice.fights;

import com.google.gson.annotations.SerializedName;

import ga.strikepractice.api.APIClass;

import java.io.Serializable;

@APIClass
public class FightStatistics implements Serializable {
    @SerializedName("kits")
    private int hits;

    @SerializedName("currentCombo")
    private int currentCombo;

    @SerializedName("longestCombo")
    private int longestCombo;

    @SerializedName("potionsThrown")
    private int potionsThrown;

    @SerializedName("potionsMissed")
    private int potionsMissed;

    @SerializedName("potionIntensities")
    private double potionIntensities;
    private transient long lastHit;

    public FightStatistics() {}

    public FightStatistics(int hits, int longestCombo, int potionsThrown,
            int potionsMissed, double potionIntensities) {
        this.hits = hits;
        this.longestCombo = longestCombo;
        this.potionsThrown = potionsThrown;
        this.potionsMissed = potionsMissed;
        this.potionIntensities = potionIntensities;
    }

    public int getHits() {
        return this.hits;
    }

    public void setHits(int hits) {
        this.hits = hits;
    }

    public int getCurrentCombo() {
        return this.currentCombo;
    }

    public void setCurrentCombo(int currentCombo) {
        this.currentCombo = currentCombo;
        if (currentCombo > this.longestCombo) {
            this.longestCombo = currentCombo;
        }
    }

    public int getLongestCombo() {
        return this.longestCombo;
    }

    public void setLongestCombo(int longestCombo) {
        this.longestCombo = longestCombo;
    }

    public int getPotionsThrown() {
        return this.potionsThrown;
    }

    public void setPotionsThrown(int potionsThrown) {
        this.potionsThrown = potionsThrown;
    }

    public int getPotionsMissed() {
        return this.potionsMissed;
    }

    public void setPotionsMissed(int potionsMissed) {
        this.potionsMissed = potionsMissed;
    }

    public void addIntensity(double amount) {
        this.potionIntensities += amount;
    }

    public long getLastHit() {
        return this.lastHit;
    }

    public void setLastHit(long lastHit) {
        this.lastHit = lastHit;
    }

    public int getAccuracy() {
        int potionsThrown = this.potionsThrown;
        return potionsThrown == 0 ? 0 : (int) Math.round(Math.ceil(this.potionIntensities / potionsThrown * 100.0));
    }
}
