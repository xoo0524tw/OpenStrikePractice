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

    public LanguageItem(ItemStack item, String language, int slot) {
        this.item = item;
        this.language = language;
        this.slot = slot;
    }

    public LanguageItem(Map<String, Object> languageItemData) {
        if (languageItemData.containsKey("language") && languageItemData.containsKey("item")
                && languageItemData.containsKey("slot")) {
            Object language = languageItemData.get("language");
            if (language instanceof String) {
                this.language = (String) language;
            }
            Object item = languageItemData.get("item");
            if (item instanceof ItemStack) {
                this.item = (ItemStack) item;
            }
            Object slot = languageItemData.get("slot");
            if (slot instanceof Integer) {
                this.slot = (Integer) slot;
            }
        }
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public void setSlot(int slot) {
        this.slot = slot;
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
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("language", this.language);
        serialized.put("slot", this.slot);
        serialized.put("item", this.item);
        return serialized;
    }

    public static LanguageItem deserialize(Map<String, Object> languageItemData) {
        return new LanguageItem(languageItemData);
    }

    public static LanguageItem valueOf(Map<String, Object> languageItemData) {
        return new LanguageItem(languageItemData);
    }
}
