package ga.strikepractice.utils;

import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemFlagUtil {
    public static ItemStack hideAllFlags(ItemStack var0) {
        if (var0 != null && var0.hasItemMeta()) {
            try {
                ItemMeta var1 = var0.getItemMeta();
                for (ItemFlag var5 : ItemFlag.values()) {
                    var1.addItemFlags(new ItemFlag[] {var5});
                }
                var0.setItemMeta(var1);
            } catch (Throwable var6) {
                if (SPDebugger.getDEBUG()) {
                    SPDebugger.debug("Couldn't set item flags for item: " + var0);
                    var6.printStackTrace();
                }
            }
        }
        return var0;
    }
}
