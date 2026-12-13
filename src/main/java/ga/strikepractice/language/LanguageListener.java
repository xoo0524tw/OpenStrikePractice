package ga.strikepractice.language;

import ga.strikepractice.StrikePractice;
import java.util.Objects;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class LanguageListener implements Listener {
    private final StrikePractice plugin;

    public LanguageListener(StrikePractice plugin) {
        checkNotNullParameter(plugin, "plugin");
        this.plugin = plugin;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent event) {
        checkNotNullParameter(event, "e");
        if (!(event.getWhoClicked() instanceof Player && ItemStackUtil.isValid(event.getCurrentItem()))) {
            return;
        }

        HumanEntity humanEntity = event.getWhoClicked();
        Objects.requireNonNull(humanEntity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) humanEntity;
        ItemStack clickedItem = event.getCurrentItem();
        String title = event.getView().getTitle();
        String languageTitle = this.plugin.getConfiguration().getString("language.title");
        if (!Objects.equals(title, CommonUtilKt.translateColors(languageTitle))) {
            return;
        }

        event.setCancelled(true);
        for (LanguageItem languageItem : this.plugin.languageItems) {
            ItemStack item = languageItem.getItem();
            ItemMeta languageMeta = item == null ? null : item.getItemMeta();
            String displayName = languageMeta == null ? null : languageMeta.getDisplayName();
            ItemMeta meta = clickedItem.getItemMeta();
            if (Objects.equals(displayName, meta != null ? meta.getDisplayName() : null)) {
                PlayerSettings.getPlayerSettings(player.getUniqueId())
                        .setLanguage(languageItem.getLanguage(), this.plugin, true);
                player.closeInventory();
                break;
            }
        }
    }
}
