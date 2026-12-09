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

    public PreviewListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        ItemStack var2 = var1.getCurrentItem();
        if (var1.getWhoClicked() instanceof Player) {
            Player var3 = (Player) var1.getWhoClicked();
            if (var1.getView()
                    .getTitle()
                    .equals(
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("preview.title")))) {
                var1.setCancelled(true);
            }
            if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                if (var2.getType() == Material.WOOL
                        && var2.getDurability() == 14
                        && var2.getItemMeta().hasDisplayName()
                        && var2.getItemMeta()
                                .getDisplayName()
                                .equals(
                                        CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("back-button-name")))) {
                    if (var3.hasMetadata("StrikePracticeBackButtonInventory")) {
                        MetadataValue var4 =
                                this.plugin.getMetadata(var3, "StrikePracticeBackButtonInventory");
                        if (var4 != null
                                && var4.value() != null
                                && var4.value() instanceof Inventory) {
                            Inventory var5 = (Inventory) var4.value();
                            if (var5.getType() == InventoryType.CHEST) {
                                var3.openInventory(var5);
                                var3.removeMetadata(
                                        "StrikePracticeBackButtonInventory", this.plugin);
                                return;
                            }
                        }
                    }
                    var3.closeInventory();
                }
                if (var1.getView()
                        .getTitle()
                        .equals(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("preview.select-kit-title")))) {
                    var1.setCancelled(true);
                    List var8 = BattleKit.getKits(var1.getCurrentItem());
                    BattleKit var9 = null;
                    for (BattleKit var7 : (Iterable<BattleKit>) (var8)) {
                        if (var7.getMergedEditor() == null) {
                            var9 = var7;
                            break;
                        }
                    }
                    BattleKit var10 =
                            this.plugin.getPlayerKitsHandler().getPlayerKits(var3).getCustomKit();
                    if (var10 != null
                            && var10.getIcon() != null
                            && var1.getCurrentItem().equals(var10.getIcon())) {
                        var9 = var10;
                    }
                    if (var9 == null) {
                        var1.getWhoClicked()
                                .sendMessage(
                                        ChatColor.RED
                                                + "Error: Invalid kit, please try another kit.");
                    } else {
                        KitPreview.openPreview((Player) var1.getWhoClicked(), var9, this.plugin);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        var1.getPlayer().removeMetadata("StrikePracticeBackButtonInventory", this.plugin);
    }
}
