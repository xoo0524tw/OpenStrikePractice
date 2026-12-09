package ga.strikepractice.utils;

import org.bukkit.potion.PotionEffect;

public class FormatUtils {
    public static String formatToSecondsAndMinutes(int var0) {
        return String.format("%02d:%02d", var0 / 60, var0 % 60);
    }

    public static String formatPotionEffect(String var0, PotionEffect var1) {
        String var2 = var1.getType().getName().replace("_", " ").toLowerCase();
        var2 = var2.substring(0, 1).toUpperCase() + var2.substring(1);
        return var0.replace("<type>", var2)
                .replace("<amplifier>", var1.getAmplifier() + 1 + "")
                .replace("<duration>", formatToSecondsAndMinutes(var1.getDuration() / 20));
    }

    public static double toTwoDecimals(double var0) {
        return (int) Math.round(var0 * 100.0) / 100.0;
    }
}
