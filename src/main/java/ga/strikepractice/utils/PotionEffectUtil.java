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
    public static Collection<PotionEffect> getPotionEffects(ItemStack var0) {
        if (var0 == null) {
            return null;
        }
        if (VersionUtil.isOrOver(1, 21, 4)) {
            ItemMeta var1 = var0.getItemMeta();
            if (!(var1 instanceof PotionMeta)) {
                return null;
            }
            PotionMeta var2 = (PotionMeta) var1;
            return PotionTools.getPotionEffects(var2);
        } else {
            return Potion.fromItemStack(var0).getEffects();
        }
    }

    public static int getPotionEffectDurability(Player var0, PotionEffectType var1) {
        for (PotionEffect var3 : var0.getActivePotionEffects()) {
            if (var3.getType() == var1) {
                return var3.getDuration();
            }
        }
        return 0;
    }
}
