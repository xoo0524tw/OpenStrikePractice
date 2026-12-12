package ga.strikepractice.preview;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.MetadataValue;

import java.util.List;

public class PreviewListener implements Listener {
    static final String backInventory = "StrikePracticeBackButtonInventory";
    private final StrikePractice plugin;

    public PreviewListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        ItemStack clickedItem = event.getCurrentItem();
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (event.getView().getTitle()
                .equals(CommonUtil.translateColors(this.plugin.getConfiguration().getString("preview.title")))) {
            event.setCancelled(true);
        }
        if (!ItemStackUtil.isValid(event.getCurrentItem())) {
            return;
        }

        if (clickedItem.getType() == Material.WOOL && clickedItem.getDurability() == 14
                && clickedItem.getItemMeta().hasDisplayName() && clickedItem.getItemMeta().getDisplayName()
                .equals(CommonUtil.translateColors(this.plugin.getConfiguration().getString("back-button-name")))) {
            if (whoClicked.hasMetadata("StrikePracticeBackButtonInventory")) {
                MetadataValue metadataValue =
                        this.plugin.getMetadata(whoClicked, "StrikePracticeBackButtonInventory");
                if (metadataValue != null && metadataValue.value() != null
                        && metadataValue.value() instanceof Inventory) {
                    Inventory inventory = (Inventory) metadataValue.value();
                    if (inventory.getType() == InventoryType.CHEST) {
                        whoClicked.openInventory(inventory);
                        whoClicked.removeMetadata("StrikePracticeBackButtonInventory", this.plugin);
                        return;
                    }
                }
            }
            whoClicked.closeInventory();
        }
        if (!event.getView().getTitle().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("preview.select-kit-title")))) {
            return;
        }

        event.setCancelled(true);
        List<BattleKit> kits = BattleKit.getKits(event.getCurrentItem());
        BattleKit kit = null;
        for (BattleKit currentKit : (Iterable<BattleKit>) (kits)) {
            if (currentKit.getMergedEditor() == null) {
                kit = currentKit;
                break;
            }
        }
        BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
        if (customKit != null && customKit.getIcon() != null
                && event.getCurrentItem().equals(customKit.getIcon())) {
            kit = customKit;
        }
        if (kit == null) {
            event.getWhoClicked().sendMessage(ChatColor.RED + "Error: Invalid kit, please try another kit.");
        } else {
            KitPreview.openPreview((Player) event.getWhoClicked(), kit, this.plugin);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        event.getPlayer().removeMetadata("StrikePracticeBackButtonInventory", this.plugin);
    }
}
