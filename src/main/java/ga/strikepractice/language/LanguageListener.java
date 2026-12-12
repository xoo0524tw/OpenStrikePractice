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

    public LanguageListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player && ItemStackUtil.isValid(e.getCurrentItem()))) {
            return;
        }

        HumanEntity humanEntity = e.getWhoClicked();
        Intrinsics.checkNotNull(humanEntity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) humanEntity;
        ItemStack clickedItem = e.getCurrentItem();
        String title = e.getView().getTitle();
        String languageTitle = this.plugin.getConfiguration().getString("language.title");
        if (!Intrinsics.areEqual(title, CommonUtilKt.translateColors(languageTitle))) {
            return;
        }

        e.setCancelled(true);
        for (LanguageItem languageItem : this.plugin.languageItems) {
            String displayName;
            label29: {
                ItemStack item = languageItem.getItem();
                if (item != null) {
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        displayName = meta.getDisplayName();
                        break label29;
                    }
                }
                displayName = null;
            }
            ItemMeta meta = clickedItem.getItemMeta();
            if (Intrinsics.areEqual(displayName, meta != null ? meta.getDisplayName() : null)) {
                PlayerSettings.getPlayerSettings(player.getUniqueId())
                        .setLanguage(languageItem.getLanguage(), this.plugin, true);
                player.closeInventory();
                break;
            }
        }
    }
}
