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

    public static void open(Player var0, StrikePractice var1) {
        int var2 = var1.getConfiguration().getInt("language.inv-size");
        Inventory var3 =
                Bukkit.createInventory(
                        null,
                        var2,
                        CommonUtil.translateColors(
                                var1.getConfiguration().getString("language.title")));
        for (int var4 = 0; var4 < 9; var4++) {
            var3.setItem(var4, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " "));
        }
        for (LanguageItem var5 : var1.languageItems) {
            var3.setItem(var5.getSlot(), var5.getItem());
        }
        var3.setItem(
                4,
                ItemStackUtil.createItem(
                        Material.getMaterial(
                                var1.getConfiguration().getString("language.your-language-item")),
                        CommonUtil.translateColors(
                                        var1.getConfiguration().getString("language.your-language"))
                                .replace(
                                        "<language>",
                                        PlayerSettings.getPlayerSettings(var0).getLanguage())));
        var3.setItem(var3.getSize() - 1, KitPreview.createBackButton(var0));
        var0.openInventory(var3);
    }

    public static void openSearched(StrikePractice var0, Player var1, String var2) {
        int var3 = var0.getConfiguration().getInt("language.inv-size");
        Inventory var4 =
                Bukkit.createInventory(
                        null,
                        var3,
                        CommonUtil.translateColors(
                                var0.getConfiguration().getString("language.title")));
        for (int var5 = 0; var5 < 9; var5++) {
            var4.setItem(var5, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " "));
        }
        var4.setItem(
                4,
                ItemStackUtil.createItem(
                        Material.getMaterial(
                                var0.getConfiguration().getString("language.your-language-item")),
                        CommonUtil.translateColors(
                                        var0.getConfiguration().getString("language.your-language"))
                                .replace(
                                        "<language>",
                                        PlayerSettings.getPlayerSettings(var1).getLanguage())));
        for (LanguageItem var6 : var0.languageItems) {
            if (var6.getLanguage().toLowerCase().contains(var2.toLowerCase())) {
                var4.addItem(new ItemStack[] {var6.getItem()});
            }
        }
        var4.setItem(var4.getSize() - 1, KitPreview.createBackButton(var1));
        var1.openInventory(var4);
    }

    public static String getDefaultLanguage(Player var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        if (var0 != null && var1.getConfiguration().getBoolean("language.automatic-language")) {
            String var2 = var1.getNMSProvider().getAccess().getLanguage(var0);
            if (var2 != null) {
                if (var2.equals("fi_FI")) {
                    Bukkit.getLogger()
                            .info(
                                    var0.getName()
                                            + "'s language was automatically detected and set to 'suomi' (Finnish)");
                    return "suomi";
                }
                if (var2.equals("en_CA")
                        || var2.equals("en_GB")
                        || var2.equals("en_AU")
                        || var2.equals("en_US")) {
                    Bukkit.getLogger()
                            .info(
                                    var0.getName()
                                            + "'s language was automatically detected and set to 'english'. Disable with language.automatic-language: false");
                    return "english";
                }
            }
        }
        return var1.getConfiguration().getString("default-language");
    }
}
