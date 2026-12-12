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

    public static void load(StrikePractice plugin) {
        setFormat(new DecimalFormat(plugin.getConfiguration().getString("enderpearl-cooldown.format")));
        setPearlName(plugin.getConfiguration().getString("enderpearl-cooldown.pearl-name"));
        setCooldown(plugin.getConfiguration().getDouble("enderpearl-cooldown.cooldown"));
        setInterval(plugin.getConfiguration().getInt("enderpearl-cooldown.interval"));
    }

    public static DecimalFormat getFormat() {
        return format;
    }

    public static void setFormat(DecimalFormat newFormat) {
        format = newFormat;
    }

    public static double getCooldown(Player player) {
        BattleKit currentKit = BattleKit.getCurrentKit(player);
        if (currentKit != null) {
            int pearlCooldown = currentKit.getPearlCooldown();
            if (pearlCooldown < 0) {
                return 0.0;
            }
            if (pearlCooldown > 0) {
                return pearlCooldown;
            }
        }
        return cooldown;
    }

    public static void setCooldown(double newCooldown) {
        cooldown = newCooldown;
    }

    public static String getPearlName() {
        return pearlName;
    }

    public static void setPearlName(String newPearlName) {
        pearlName = newPearlName;
    }

    public static int getInterval() {
        return interval;
    }

    public static void setInterval(int newInterval) {
        interval = newInterval;
    }

    public static double getCooldown() {
        return cooldown;
    }
}
