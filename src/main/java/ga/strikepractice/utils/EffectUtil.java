package ga.strikepractice.utils;

import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class EffectUtil {
    public static String effectToString(PotionEffect potionEffect) {
        return potionEffect.getType() + "/" + potionEffect.getAmplifier() + "/" + potionEffect.getDuration();
    }

    public static PotionEffect fromString(String serialized) {
        String[] parts = serialized.split("/");
        return new PotionEffect(PotionEffectType.getByName(parts[0]), Integer.parseInt(parts[2]),
                Integer.parseInt(parts[1]));
    }
}
