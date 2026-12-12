package ga.strikepractice.tools;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;
import java.util.Collections;

public class PotionTools {
    public static Collection<PotionEffect> getPotionEffects(PotionMeta potionMeta) {
        if (potionMeta == null) {
            return Collections.emptyList();
        }
        return potionMeta.getBasePotionType() == null ? potionMeta.getCustomEffects()
                : potionMeta.getBasePotionType().getPotionEffects();
    }

    public static void applyEffects(Player player, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof PotionMeta) {
            applyEffects(player, (PotionMeta) meta);
        }
    }

    public static void applyEffects(Player player, PotionMeta potionMeta) {
        for (PotionEffect potionEffect : getPotionEffects(potionMeta)) {
            player.addPotionEffect(potionEffect);
        }
    }
}
