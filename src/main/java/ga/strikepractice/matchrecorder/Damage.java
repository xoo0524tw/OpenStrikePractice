package ga.strikepractice.matchrecorder;

public class Damage {
    private final boolean sharpness;
    private final boolean critical;
    private final boolean burn;

    public Damage(boolean sharpness, boolean critical, boolean burn) {
        this.sharpness = sharpness;
        this.critical = critical;
        this.burn = burn;
    }

    public boolean isBurn() {
        return this.burn;
    }

    public boolean isCritical() {
        return this.critical;
    }

    public boolean isSharpness() {
        return this.sharpness;
    }

    public static Damage fromString(String serialized) {
        String[] parts = serialized.split(":");
        try {
            return new Damage(Boolean.parseBoolean(parts[0]), Boolean.parseBoolean(parts[1]),
                    Boolean.parseBoolean(parts[2]));
        } catch (Exception ignored) {
            return new Damage(false, false, false);
        }
    }

    @Override
    public String toString() {
        return this.sharpness + ":" + this.critical + ":" + this.burn;
    }
}
