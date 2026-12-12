package ga.strikepractice.utils;

import org.bukkit.potion.PotionEffect;

public class FormatUtils {
    public static String formatToSecondsAndMinutes(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    public static String formatPotionEffect(String name, PotionEffect potionEffect) {
        String lowerCase = potionEffect.getType().getName().replace("_", " ").toLowerCase();
        lowerCase = lowerCase.substring(0, 1).toUpperCase() + lowerCase.substring(1);
        return name.replace("<type>", lowerCase).replace("<amplifier>", potionEffect.getAmplifier() + 1 + "")
                .replace("<duration>", formatToSecondsAndMinutes(potionEffect.getDuration() / 20));
    }

    public static double toTwoDecimals(double number) {
        return (int) Math.round(number * 100.0) / 100.0;
    }
}
