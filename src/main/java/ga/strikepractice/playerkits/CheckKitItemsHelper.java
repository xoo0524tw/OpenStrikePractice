package ga.strikepractice.playerkits;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.Map.Entry;
import java.util.Objects;

public class CheckKitItemsHelper {
    private CheckKitItemsHelper() {}

    public static boolean isValidEditedKit(BattleKit var0, BattleKit var1) {
        return var1 == null || validateItems(var0, var1);
    }

    private static boolean validateItems(BattleKit var0, BattleKit var1) {
        for (int var2 = 0; var2 < var0.getInv().length; var2++) {
            ItemStack var3 = var0.getInv()[var2];
            if (!var1.isChestAccess() && var3 != null) {
                int var4 = countMatchingItems(var3, var0.getInv());
                int var5 = countMatchingItems(var3, var1.getInv());
                if (var4 > var5) {
                    Bukkit.getLogger()
                            .warning(
                                    "Edited kit has "
                                            + var4
                                            + "x while the original kit has "
                                            + var5
                                            + "x "
                                            + var3
                                            + ". Not saving the kit.");
                    return false;
                }
            }
            if (!isItemAllowed(var1, var3)) {
                return false;
            }
        }
        int var6 = countMatchingItems(var0.getHelmet(), var0.getInv());
        int var7 = countMatchingItems(var0.getChestplate(), var0.getInv());
        int var8 = countMatchingItems(var0.getLeggings(), var0.getInv());
        int var9 = countMatchingItems(var0.getBoots(), var0.getInv());
        return isItemAllowed(var1, var0.getHelmet())
                && (var6 == 0 || countMatchingItems(var0.getHelmet(), var1.getInv()) > 0)
                && isItemAllowed(var1, var0.getChestplate())
                && (var7 == 0 || countMatchingItems(var0.getChestplate(), var1.getInv()) > 0)
                && isItemAllowed(var1, var0.getLeggings())
                && (var8 == 0 || countMatchingItems(var0.getLeggings(), var1.getInv()) > 0)
                && isItemAllowed(var1, var0.getBoots())
                && (var9 == 0 || countMatchingItems(var0.getBoots(), var1.getInv()) > 0);
    }

    private static int countMatchingItems(ItemStack var0, ItemStack... var1) {
        int var2 = 0;
        if (var0 != null && !ItemStackUtil.getItemTypeName(var0).equals("AIR")) {
            for (ItemStack var6 : var1) {
                if (var6 != null
                        && ItemStackUtil.getItemTypeName(var6)
                                .equals(ItemStackUtil.getItemTypeName(var0))) {
                    var2 += var6.getAmount();
                }
            }
            return var2;
        } else {
            return 0;
        }
    }

    private static boolean isItemAllowed(BattleKit var0, ItemStack var1) {
        if (var1 == null) {
            return true;
        }
        ItemStack var2 = var1.clone();
        for (ItemStack var6 : var0.getInv()) {
            if (var6 != null) {
                var2.setAmount(var6.getAmount());
                if (itemEqualsIgnoringCustomizations(var2, var6)) {
                    return true;
                }
            }
        }
        if (var0.getHelmet() != null) {
            var2.setAmount(var0.getHelmet().getAmount());
            if (itemEqualsIgnoringCustomizations(var2, var0.getHelmet())) {
                return true;
            }
        }
        if (var0.getChestplate() != null) {
            var2.setAmount(var0.getChestplate().getAmount());
            if (itemEqualsIgnoringCustomizations(var2, var0.getChestplate())) {
                return true;
            }
        }
        if (var0.getLeggings() != null) {
            var2.setAmount(var0.getLeggings().getAmount());
            if (itemEqualsIgnoringCustomizations(var2, var0.getLeggings())) {
                return true;
            }
        }
        if (var0.getBoots() != null) {
            var2.setAmount(var0.getBoots().getAmount());
            return itemEqualsIgnoringCustomizations(var2, var0.getBoots());
        } else {
            return false;
        }
    }

    private static boolean itemEqualsIgnoringCustomizations(ItemStack var0, ItemStack var1) {
        if (var0 != null && var1 != null) {
            if (var0.getType() != var1.getType()) {
                if (SPDebugger.getTRACE()) {
                    SPDebugger.trace(
                            "itemEqualsIgnoringCustomizations: item1.getType() != item2.getType()");
                }
                return false;
            } else if (var0.getDurability() != var1.getDurability()) {
                if (SPDebugger.getTRACE()) {
                    SPDebugger.trace(
                            "itemEqualsIgnoringCustomizations: item1.getDurability() != item2.getDurability()");
                }
                return false;
            } else if (var0.getEnchantments().size() != var1.getEnchantments().size()) {
                if (SPDebugger.getTRACE()) {
                    SPDebugger.trace(
                            "itemEqualsIgnoringCustomizations: item1.getEnchantments().size() != item2.getEnchantments().size()");
                }
                return false;
            } else {
                for (Entry var3 : var0.getEnchantments().entrySet()) {
                    if (!var1.getEnchantments().containsKey(var3.getKey())
                            || !Objects.equals(
                                    var1.getEnchantments().get(var3.getKey()), var3.getValue())) {
                        if (SPDebugger.getTRACE()) {
                            SPDebugger.trace(
                                    "itemEqualsIgnoringCustomizations: !item2.getEnchantments().containsKey(entry.getKey()) || !Objects.equals(item2.getEnchantments().get(entry.getKey()), entry.getValue())");
                        }
                        return false;
                    }
                }
                return true;
            }
        } else {
            if (SPDebugger.getTRACE()) {
                SPDebugger.trace("itemEqualsIgnoringCustomizations: item1 or item2 is null");
            }
            return var0 == var1;
        }
    }
}
