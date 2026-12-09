package ga.strikepractice.language;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.ItemStackUtil;

import kotlin.jvm.internal.Intrinsics;

import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class LanguageListener implements Listener {
    private final StrikePractice plugin;

    public LanguageListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player && ItemStackUtil.isValid(e.getCurrentItem())) {
            HumanEntity var10000 = e.getWhoClicked();
            Intrinsics.checkNotNull(
                    var10000, "null cannot be cast to non-null type org.bukkit.entity.Player");
            Player var2 = (Player) var10000;
            ItemStack var3 = e.getCurrentItem();
            String var6 = e.getView().getTitle();
            String var10001 = this.plugin.getConfiguration().getString("language.title");
            if (Intrinsics.areEqual(var6, CommonUtilKt.translateColors(var10001))) {
                e.setCancelled(true);
                for (LanguageItem var5 : this.plugin.languageItems) {
                    String var9;
                    label29:
                    {
                        ItemStack var7 = var5.getItem();
                        if (var7 != null) {
                            ItemMeta var8 = var7.getItemMeta();
                            if (var8 != null) {
                                var9 = var8.getDisplayName();
                                break label29;
                            }
                        }
                        var9 = null;
                    }
                    ItemMeta var10 = var3.getItemMeta();
                    if (Intrinsics.areEqual(var9, var10 != null ? var10.getDisplayName() : null)) {
                        PlayerSettings.getPlayerSettings(var2.getUniqueId())
                                .setLanguage(var5.getLanguage(), this.plugin, true);
                        var2.closeInventory();
                        break;
                    }
                }
            }
        }
    }
}
