package ga.strikepractice.utils;

import ga.strikepractice.tools.PotionTools;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;

public class PotionEffectUtil {
    public static Collection<PotionEffect> getPotionEffects(ItemStack item) {
        if (item == null) {
            return null;
        }
        if (!VersionUtil.isOrOver(1, 21, 4)) {
            return Potion.fromItemStack(item).getEffects();
        }

        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof PotionMeta)) {
            return null;
        }
        PotionMeta potionMeta = (PotionMeta) meta;
        return PotionTools.getPotionEffects(potionMeta);
    }

    public static int getPotionEffectDurability(Player player, PotionEffectType potionEffectType) {
        for (PotionEffect potionEffect : player.getActivePotionEffects()) {
            if (potionEffect.getType() == potionEffectType) {
                return potionEffect.getDuration();
            }
        }
        return 0;
    }
}
