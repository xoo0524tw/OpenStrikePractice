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

    public KnockbackValues(StrikePractice plugin, String identifier) {
        this.identifier = identifier;
        this.plugin = plugin;
        this.airHorizontal = plugin.getConfiguration().getDouble("knockback." + identifier + ".air-horizontal");
        this.airVertical = plugin.getConfiguration().getDouble("knockback." + identifier + ".air-vertical");
        this.horizontal = plugin.getConfiguration().getDouble("knockback." + identifier + ".horizontal");
        this.vertical = plugin.getConfiguration().getDouble("knockback." + identifier + ".vertical");
        this.airHorizontalMax = plugin.getConfiguration()
                .getDouble("knockback." + identifier + ".air-horizontal-max");
        this.airVerticalMax = plugin.getConfiguration().getDouble("knockback." + identifier + ".air-vertical-max");
        this.horizontalMax = plugin.getConfiguration().getDouble("knockback." + identifier + ".horizontal-max");
        this.verticalMax = plugin.getConfiguration().getDouble("knockback." + identifier + ".vertical-max");
    }

    public String getIdentifier() {
        return this.identifier;
    }

    public double getAirHorizontal() {
        return this.airHorizontalMax == 0.0 ? this.airHorizontal
                : this.random(this.airHorizontal, this.airHorizontalMax);
    }

    public double getAirVertical() {
        return this.airVerticalMax == 0.0 ? this.airVertical : this.random(this.airVertical, this.airVerticalMax);
    }

    public double getHorizontal() {
        return this.horizontalMax == 0.0 ? this.horizontal : this.random(this.horizontal, this.horizontalMax);
    }

    public double getVertical() {
        return this.verticalMax == 0.0 ? this.vertical : this.random(this.vertical, this.verticalMax);
    }

    public void setAirHorizontal(double airHorizontal) {
        this.airHorizontal = airHorizontal;
    }

    public void setAirVertical(double airVertical) {
        this.airVertical = airVertical;
    }

    public void setHorizontal(double horizontal) {
        this.horizontal = horizontal;
    }

    public void setVertical(double vertical) {
        this.vertical = vertical;
    }

    public void save() {
        this.plugin.getConfiguration().set("knockback." + this.identifier + ".air-horizontal", this.airHorizontal);
        this.plugin.getConfiguration().set("knockback." + this.identifier + ".air-vertical", this.airVertical);
        this.plugin.getConfiguration().set("knockback." + this.identifier + ".horizontal", this.horizontal);
        this.plugin.getConfiguration().set("knockback." + this.identifier + ".vertical", this.vertical);
        this.plugin.saveConfig();
    }

    private double random(double minimum, double maximum) {
        return minimum + StrikePractice.random.nextDouble() * (maximum - minimum);
    }
}
