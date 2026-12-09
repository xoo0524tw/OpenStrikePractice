package ga.strikepractice.epearlcooldown;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.entity.Player;

import java.text.DecimalFormat;

public class PearlManager {
    private static String pearlName;
    private static double cooldown;
    private static int interval;
    private static DecimalFormat format;

    public static void load(StrikePractice var0) {
        setFormat(
                new DecimalFormat(var0.getConfiguration().getString("enderpearl-cooldown.format")));
        setPearlName(var0.getConfiguration().getString("enderpearl-cooldown.pearl-name"));
        setCooldown(var0.getConfiguration().getDouble("enderpearl-cooldown.cooldown"));
        setInterval(var0.getConfiguration().getInt("enderpearl-cooldown.interval"));
    }

    public static DecimalFormat getFormat() {
        return format;
    }

    public static void setFormat(DecimalFormat var0) {
        format = var0;
    }

    public static double getCooldown(Player var0) {
        BattleKit var1 = BattleKit.getCurrentKit(var0);
        if (var1 != null) {
            int var2 = var1.getPearlCooldown();
            if (var2 < 0) {
                return 0.0;
            }
            if (var2 > 0) {
                return var2;
            }
        }
        return cooldown;
    }

    public static void setCooldown(double var0) {
        cooldown = var0;
    }

    public static String getPearlName() {
        return pearlName;
    }

    public static void setPearlName(String var0) {
        pearlName = var0;
    }

    public static int getInterval() {
        return interval;
    }

    public static void setInterval(int var0) {
        interval = var0;
    }

    public static double getCooldown() {
        return cooldown;
    }
}
