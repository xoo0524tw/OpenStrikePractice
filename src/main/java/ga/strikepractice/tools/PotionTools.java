package ga.strikepractice.tools;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;
import java.util.Collections;

public class PotionTools {
    public static Collection<PotionEffect> getPotionEffects(PotionMeta var0) {
        if (var0 == null) {
            return Collections.emptyList();
        } else {
            return var0.getBasePotionType() == null
                    ? var0.getCustomEffects()
                    : var0.getBasePotionType().getPotionEffects();
        }
    }

    public static void applyEffects(Player var0, ItemStack var1) {
        ItemMeta var2 = var1.getItemMeta();
        if (var2 instanceof PotionMeta) {
            applyEffects(var0, (PotionMeta) var2);
        }
    }

    public static void applyEffects(Player var0, PotionMeta var1) {
        for (PotionEffect var3 : getPotionEffects(var1)) {
            var0.addPotionEffect(var3);
        }
    }
}
