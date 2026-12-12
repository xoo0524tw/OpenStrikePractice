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

    public static boolean isValidEditedKit(BattleKit editedKit, BattleKit originalKit) {
        return originalKit == null || validateItems(editedKit, originalKit);
    }

    private static boolean validateItems(BattleKit editedKit, BattleKit originalKit) {
        for (int index = 0; index < editedKit.getInv().length; index++) {
            ItemStack item = editedKit.getInv()[index];
            if (!originalKit.isChestAccess() && item != null) {
                int expectedCount = countMatchingItems(item, editedKit.getInv());
                int actualCount = countMatchingItems(item, originalKit.getInv());
                if (expectedCount > actualCount) {
                    Bukkit.getLogger().warning("Edited kit has " + expectedCount + "x while the original kit has "
                            + actualCount + "x " + item + ". Not saving the kit.");
                    return false;
                }
            }
            if (!isItemAllowed(originalKit, item)) {
                return false;
            }
        }
        int helmetCount = countMatchingItems(editedKit.getHelmet(), editedKit.getInv());
        int chestplateCount = countMatchingItems(editedKit.getChestplate(), editedKit.getInv());
        int leggingsCount = countMatchingItems(editedKit.getLeggings(), editedKit.getInv());
        int bootsCount = countMatchingItems(editedKit.getBoots(), editedKit.getInv());
        return isItemAllowed(originalKit, editedKit.getHelmet()) && (helmetCount == 0
                || countMatchingItems(editedKit.getHelmet(), originalKit.getInv()) > 0)
                && isItemAllowed(originalKit, editedKit.getChestplate()) && (chestplateCount == 0
                || countMatchingItems(editedKit.getChestplate(), originalKit.getInv()) > 0)
                && isItemAllowed(originalKit, editedKit.getLeggings()) && (leggingsCount == 0
                || countMatchingItems(editedKit.getLeggings(), originalKit.getInv()) > 0)
                && isItemAllowed(originalKit, editedKit.getBoots()) && (bootsCount == 0
                || countMatchingItems(editedKit.getBoots(), originalKit.getInv()) > 0);
    }

    private static int countMatchingItems(ItemStack item, ItemStack... items) {
        int count = 0;
        if (!(item != null && !ItemStackUtil.getItemTypeName(item).equals("AIR"))) {
            return 0;
        }

        for (ItemStack currentItem : items) {
            if (currentItem != null && ItemStackUtil.getItemTypeName(currentItem)
                    .equals(ItemStackUtil.getItemTypeName(item))) {
                count += currentItem.getAmount();
            }
        }
        return count;
    }

    private static boolean isItemAllowed(BattleKit kit, ItemStack item) {
        if (item == null) {
            return true;
        }
        ItemStack otherItem = item.clone();
        for (ItemStack currentItem : kit.getInv()) {
            if (currentItem != null) {
                otherItem.setAmount(currentItem.getAmount());
                if (itemEqualsIgnoringCustomizations(otherItem, currentItem)) {
                    return true;
                }
            }
        }
        if (kit.getHelmet() != null) {
            otherItem.setAmount(kit.getHelmet().getAmount());
            if (itemEqualsIgnoringCustomizations(otherItem, kit.getHelmet())) {
                return true;
            }
        }
        if (kit.getChestplate() != null) {
            otherItem.setAmount(kit.getChestplate().getAmount());
            if (itemEqualsIgnoringCustomizations(otherItem, kit.getChestplate())) {
                return true;
            }
        }
        if (kit.getLeggings() != null) {
            otherItem.setAmount(kit.getLeggings().getAmount());
            if (itemEqualsIgnoringCustomizations(otherItem, kit.getLeggings())) {
                return true;
            }
        }
        if (kit.getBoots() == null) {
            return false;
        }

        otherItem.setAmount(kit.getBoots().getAmount());
        return itemEqualsIgnoringCustomizations(otherItem, kit.getBoots());
    }

    private static boolean itemEqualsIgnoringCustomizations(ItemStack firstItem, ItemStack secondItem) {
        if (!(firstItem != null && secondItem != null)) {
            if (SPDebugger.getTRACE()) {
                SPDebugger.trace("itemEqualsIgnoringCustomizations: item1 or item2 is null");
            }
            return firstItem == secondItem;
        }

        if (firstItem.getType() != secondItem.getType()) {
            if (SPDebugger.getTRACE()) {
                SPDebugger.trace("itemEqualsIgnoringCustomizations: item1.getType() != item2.getType()");
            }
            return false;
        }
        if (firstItem.getDurability() != secondItem.getDurability()) {
            if (SPDebugger.getTRACE()) {
                SPDebugger.trace(
                        "itemEqualsIgnoringCustomizations: item1.getDurability() != item2.getDurability()");
            }
            return false;
        }
        if (firstItem.getEnchantments().size() != secondItem.getEnchantments().size()) {
            if (SPDebugger.getTRACE()) {
                SPDebugger.trace(
                        "itemEqualsIgnoringCustomizations: item1.getEnchantments().size() != item2.getEnchantments().size()");
            }
            return false;
        }
        for (Entry<org.bukkit.enchantments.Enchantment, Integer> entry : firstItem.getEnchantments().entrySet()) {
            if (!secondItem.getEnchantments().containsKey(entry.getKey())
                    || !Objects.equals(secondItem.getEnchantments().get(entry.getKey()), entry.getValue())) {
                if (SPDebugger.getTRACE()) {
                    SPDebugger.trace(
                            "itemEqualsIgnoringCustomizations: !item2.getEnchantments().containsKey(entry.getKey()) || !Objects.equals(item2.getEnchantments().get(entry.getKey()), entry.getValue())");
                }
                return false;
            }
        }
        return true;
    }
}
