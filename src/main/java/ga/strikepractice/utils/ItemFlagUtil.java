package ga.strikepractice.utils;

import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemFlagUtil {
    public static ItemStack hideAllFlags(ItemStack item) {
        if (item != null && item.hasItemMeta()) {
            try {
                ItemMeta meta = item.getItemMeta();
                for (ItemFlag itemFlag : ItemFlag.values()) {
                    meta.addItemFlags(new ItemFlag[] {itemFlag});
                }
                item.setItemMeta(meta);
            } catch (Throwable failure) {
                if (SPDebugger.getDEBUG()) {
                    SPDebugger.debug("Couldn't set item flags for item: " + item);
                    failure.printStackTrace();
                }
            }
        }
        return item;
    }
}
