package ga.strikepractice.knockback;

import ga.strikepractice.StrikePractice;

public class KnockbackValues {
    private final StrikePractice plugin;
    private final String identifier;
    private double airHorizontal;
    private double airVertical;
    private double horizontal;
    private double vertical;
    private final double airHorizontalMax;
    private final double airVerticalMax;
    private final double horizontalMax;
    private final double verticalMax;

    public KnockbackValues(StrikePractice var1, String var2) {
        this.identifier = var2;
        this.plugin = var1;
        this.airHorizontal =
                var1.getConfiguration().getDouble("knockback." + var2 + ".air-horizontal");
        this.airVertical = var1.getConfiguration().getDouble("knockback." + var2 + ".air-vertical");
        this.horizontal = var1.getConfiguration().getDouble("knockback." + var2 + ".horizontal");
        this.vertical = var1.getConfiguration().getDouble("knockback." + var2 + ".vertical");
        this.airHorizontalMax =
                var1.getConfiguration().getDouble("knockback." + var2 + ".air-horizontal-max");
        this.airVerticalMax =
                var1.getConfiguration().getDouble("knockback." + var2 + ".air-vertical-max");
        this.horizontalMax =
                var1.getConfiguration().getDouble("knockback." + var2 + ".horizontal-max");
        this.verticalMax = var1.getConfiguration().getDouble("knockback." + var2 + ".vertical-max");
    }

    public String getIdentifier() {
        return this.identifier;
    }

    public double getAirHorizontal() {
        return this.airHorizontalMax == 0.0
                ? this.airHorizontal
                : this.random(this.airHorizontal, this.airHorizontalMax);
    }

    public double getAirVertical() {
        return this.airVerticalMax == 0.0
                ? this.airVertical
                : this.random(this.airVertical, this.airVerticalMax);
    }

    public double getHorizontal() {
        return this.horizontalMax == 0.0
                ? this.horizontal
                : this.random(this.horizontal, this.horizontalMax);
    }

    public double getVertical() {
        return this.verticalMax == 0.0
                ? this.vertical
                : this.random(this.vertical, this.verticalMax);
    }

    public void setAirHorizontal(double var1) {
        this.airHorizontal = var1;
    }

    public void setAirVertical(double var1) {
        this.airVertical = var1;
    }

    public void setHorizontal(double var1) {
        this.horizontal = var1;
    }

    public void setVertical(double var1) {
        this.vertical = var1;
    }

    public void save() {
        this.plugin
                .getConfiguration()
                .set("knockback." + this.identifier + ".air-horizontal", this.airHorizontal);
        this.plugin
                .getConfiguration()
                .set("knockback." + this.identifier + ".air-vertical", this.airVertical);
        this.plugin
                .getConfiguration()
                .set("knockback." + this.identifier + ".horizontal", this.horizontal);
        this.plugin
                .getConfiguration()
                .set("knockback." + this.identifier + ".vertical", this.vertical);
        this.plugin.saveConfig();
    }

    private double random(double var1, double var3) {
        return var1 + StrikePractice.random.nextDouble() * (var3 - var1);
    }
}
