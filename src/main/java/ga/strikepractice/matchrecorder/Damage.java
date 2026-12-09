package ga.strikepractice.matchrecorder;

public class Damage {
    private final boolean sharpness;
    private final boolean critical;
    private final boolean burn;

    public Damage(boolean var1, boolean var2, boolean var3) {
        this.sharpness = var1;
        this.critical = var2;
        this.burn = var3;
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

    public static Damage fromString(String var0) {
        String[] var1 = var0.split(":");
        try {
            return new Damage(
                    Boolean.parseBoolean(var1[0]),
                    Boolean.parseBoolean(var1[1]),
                    Boolean.parseBoolean(var1[2]));
        } catch (Exception var3) {
            return new Damage(false, false, false);
        }
    }

    @Override
    public String toString() {
        return this.sharpness + ":" + this.critical + ":" + this.burn;
    }
}
