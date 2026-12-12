package ga.strikepractice.language;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class LanguageManager {
    public static void open(Player player, StrikePractice plugin) {
        int languageInvSize = plugin.getConfiguration().getInt("language.inv-size");
        Inventory inventory = Bukkit.createInventory(null, languageInvSize,
                CommonUtil.translateColors(plugin.getConfiguration().getString("language.title")));
        for (int index = 0; index < 9; index++) {
            inventory.setItem(index, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " "));
        }
        for (LanguageItem languageItem : plugin.languageItems) {
            inventory.setItem(languageItem.getSlot(), languageItem.getItem());
        }
        inventory.setItem(4, ItemStackUtil.createItem(Material.getMaterial(
                plugin.getConfiguration().getString("language.your-language-item")),
                CommonUtil.translateColors(plugin.getConfiguration().getString("language.your-language"))
                .replace("<language>", PlayerSettings.getPlayerSettings(player).getLanguage())));
        inventory.setItem(inventory.getSize() - 1, KitPreview.createBackButton(player));
        player.openInventory(inventory);
    }

    public static void openSearched(StrikePractice plugin, Player player, String query) {
        int languageInvSize = plugin.getConfiguration().getInt("language.inv-size");
        Inventory inventory = Bukkit.createInventory(null, languageInvSize,
                CommonUtil.translateColors(plugin.getConfiguration().getString("language.title")));
        for (int index = 0; index < 9; index++) {
            inventory.setItem(index, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " "));
        }
        inventory.setItem(4, ItemStackUtil.createItem(Material.getMaterial(
                plugin.getConfiguration().getString("language.your-language-item")),
                CommonUtil.translateColors(plugin.getConfiguration().getString("language.your-language"))
                .replace("<language>", PlayerSettings.getPlayerSettings(player).getLanguage())));
        for (LanguageItem languageItem : plugin.languageItems) {
            if (languageItem.getLanguage().toLowerCase().contains(query.toLowerCase())) {
                inventory.addItem(new ItemStack[] {languageItem.getItem()});
            }
        }
        inventory.setItem(inventory.getSize() - 1, KitPreview.createBackButton(player));
        player.openInventory(inventory);
    }

    public static String getDefaultLanguage(Player player) {
        StrikePractice plugin = StrikePractice.getInstance();
        if (player != null && plugin.getConfiguration().getBoolean("language.automatic-language")) {
            String language = plugin.getNMSProvider().getAccess().getLanguage(player);
            if (language != null) {
                if (language.equals("fi_FI")) {
                    Bukkit.getLogger().info(player.getName()
                            + "'s language was automatically detected and set to 'suomi' (Finnish)");
                    return "suomi";
                }
                if (language.equals("en_CA") || language.equals("en_GB") || language.equals("en_AU")
                        || language.equals("en_US")) {
                    Bukkit.getLogger().info(player.getName()
                            + "'s language was automatically detected and set to 'english'. Disable with language.automatic-language: false");
                    return "english";
                }
            }
        }
        return plugin.getConfiguration().getString("default-language");
    }
}
