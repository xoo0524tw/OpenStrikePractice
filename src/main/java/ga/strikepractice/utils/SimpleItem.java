package ga.strikepractice.utils;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public class SimpleItem {
    private boolean enchanted;
    private final Material material;
    private final short durability;

    public SimpleItem(Material material, short durability) {
        this.material = material;
        this.durability = durability;
    }

    public SimpleItem(ItemStack item) {
        if (item == null) {
            item = new ItemStack(Material.AIR);
        }
        this.material = item.getType();
        this.durability = item.getDurability();
        this.enchanted = item.getEnchantments() != null && !item.getEnchantments().isEmpty();
    }

    public SimpleItem(Material material, boolean enchanted, short durability) {
        this.material = material;
        this.enchanted = enchanted;
        this.durability = durability;
    }

    public ItemStack toItemStack() {
        ItemStack item = new ItemStack(this.material);
        item.setDurability(this.durability);
        if (this.enchanted) {
            item.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
        }
        return item;
    }

    public Material getMaterial() {
        return this.material;
    }

    public boolean isEnchanted() {
        return this.enchanted;
    }

    public short getDurability() {
        return this.durability;
    }

    public boolean isSimilar(SimpleItem simpleItem) {
        return simpleItem != null && this.material == simpleItem.getMaterial()
                && this.enchanted == simpleItem.isEnchanted();
    }
}
