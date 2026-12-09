package ga.strikepractice.language;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

@SerializableAs("LanguageItem")
public class LanguageItem implements ConfigurationSerializable {
    private int slot;
    private ItemStack item;
    private String language;

    public LanguageItem(ItemStack var1, String var2, int var3) {
        this.item = var1;
        this.language = var2;
        this.slot = var3;
    }

    public LanguageItem(Map<String, Object> var1) {
        if (var1.containsKey("language") && var1.containsKey("item") && var1.containsKey("slot")) {
            Object var2 = var1.get("language");
            if (var2 instanceof String) {
                this.language = (String) var2;
            }
            Object var3 = var1.get("item");
            if (var3 instanceof ItemStack) {
                this.item = (ItemStack) var3;
            }
            Object var4 = var1.get("slot");
            if (var4 instanceof Integer) {
                this.slot = (Integer) var4;
            }
        }
    }

    public void setLanguage(String var1) {
        this.language = var1;
    }

    public void setItem(ItemStack var1) {
        this.item = var1;
    }

    public void setSlot(int var1) {
        this.slot = var1;
    }

    public String getLanguage() {
        return this.language;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public int getSlot() {
        return this.slot;
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("language", this.language);
        var1.put("slot", this.slot);
        var1.put("item", this.item);
        return var1;
    }

    public static LanguageItem deserialize(Map<String, Object> var0) {
        return new LanguageItem(var0);
    }

    public static LanguageItem valueOf(Map<String, Object> var0) {
        return new LanguageItem(var0);
    }
}
