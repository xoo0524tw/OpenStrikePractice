package ga.strikepractice.utils;

import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class EffectUtil {
    public static String effectToString(PotionEffect var0) {
        return var0.getType() + "/" + var0.getAmplifier() + "/" + var0.getDuration();
    }

    public static PotionEffect fromString(String var0) {
        String[] var1 = var0.split("/");
        return new PotionEffect(
                PotionEffectType.getByName(var1[0]),
                Integer.parseInt(var1[2]),
                Integer.parseInt(var1[1]));
    }
}
