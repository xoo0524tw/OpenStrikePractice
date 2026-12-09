package ga.strikepractice.utils;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public class SimpleItem {
    private boolean enchanted;
    private final Material material;
    private final short durability;

    public SimpleItem(Material var1, short var2) {
        this.material = var1;
        this.durability = var2;
    }

    public SimpleItem(ItemStack var1) {
        if (var1 == null) {
            var1 = new ItemStack(Material.AIR);
        }
        this.material = var1.getType();
        this.durability = var1.getDurability();
        this.enchanted = var1.getEnchantments() != null && !var1.getEnchantments().isEmpty();
    }

    public SimpleItem(Material var1, boolean var2, short var3) {
        this.material = var1;
        this.enchanted = var2;
        this.durability = var3;
    }

    public ItemStack toItemStack() {
        ItemStack var1 = new ItemStack(this.material);
        var1.setDurability(this.durability);
        if (this.enchanted) {
            var1.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
        }
        return var1;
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

    public boolean isSimilar(SimpleItem var1) {
        return var1 != null
                && this.material == var1.getMaterial()
                && this.enchanted == var1.isEnchanted();
    }
}
