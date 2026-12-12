package ga.strikepractice.playerkits.kiteditor;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SoundManager;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Optional;

public class KitEditorListener implements Listener {
    private final StrikePractice plugin;

    public KitEditorListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (KitEditorManager.isEditing(player)) {
            event.setCancelled(true);
        }
        if (!event.getAction().equals(Action.RIGHT_CLICK_BLOCK)) {
            return;
        }

        if (event.getClickedBlock().getType() == Material.ANVIL) {
            if (KitEditorManager.isEditing(player)
                    && !this.plugin.getConfiguration().getBoolean("legacy-kit-editor")) {
                KitEditorGUI.open(player);
            } else if (this.plugin.getConfiguration().getBoolean("kit-editor-anvil")) {
                this.plugin.getPlayerKitsHandler().openKitEditor(player);
            }
        } else if (event.getClickedBlock().getType().toString().contains("DOOR")
                && KitEditorManager.isEditing(player)) {
            KitEditorManager.leaveEditor(player);
        } else if (event.getClickedBlock().getType().toString().contains("CHEST")
                && KitEditorManager.isEditing(player)) {
            BattleKit kitEditing = KitEditorManager.getKitEditing(player);
            if (!(kitEditing != null && kitEditing.isChestAccess())) {
                return;
            }

            SoundManager.playSoundForPlayer(
                    player, event.getClickedBlock().getLocation(), "CHEST_OPEN", 1.0F, 0.6F);
            Inventory inventory = Bukkit.createInventory(null, 45);
            ItemStack[] items = (ItemStack[]) kitEditing.getInv().clone();
            inventory.setContents(items);
            player.openInventory(inventory);
        } else if (event.getClickedBlock().getState() instanceof Sign && KitEditorManager.isEditing(player)) {
            Sign sign = (Sign) event.getClickedBlock().getState();
            if (!(sign.getLines() != null && sign.getLines().length > 0)) {
                return;
            }

            if (sign.getLines()[0].toLowerCase().contains(this.plugin.getConfiguration()
                    .getString("kit-editor-save-sing-line-1").toLowerCase())) {
                BattleKit kitEditing = KitEditorManager.getKitEditing(player);
                ItemStack icon = kitEditing.getIcon().clone();
                ItemMeta meta = icon.getItemMeta();
                meta.setDisplayName(KitEditorGUI.getKitDisplayName(kitEditing, 1));
                icon.setItemMeta(meta);
                KitEditorManager.saveEditedKit(player, kitEditing, kitEditing.getName() + "-1", icon);
            } else if (sign.getLines()[0].toLowerCase().contains(this.plugin.getConfiguration()
                    .getString("kit-editor-leave-line-1").toLowerCase())) {
                KitEditorManager.leaveEditor(player);
            } else if (sign.getLines()[0].toLowerCase().contains(this.plugin.getConfiguration()
                    .getString("kit-editor-reset-kit-line-1").toLowerCase())) {
                KitEditorManager.resetKit(player);
            }
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getFrom() != null && event.getFrom().getWorld() != null && event.getTo() != null
                && event.getTo().getWorld() != null && KitEditorManager.isEditing(event.getPlayer())
                && (!event.getFrom().getWorld().getName().equals(event.getTo().getWorld().getName())
                || event.getFrom().distanceSquared(event.getTo()) > 9.0)) {
            KitEditorManager.leaveEditor(event.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (!(KitEditorManager.isEditing(whoClicked) && event.getClickedInventory() == whoClicked.getInventory()
                && event.getSlotType().equals(SlotType.ARMOR) && !StrikePractice.getInstance()
                .getConfiguration().getBoolean("kit-editor.allow-editing-armor"))) {
            return;
        }

        SPDebugger.debug("Prevented taking off armor in kit editor, slot " + event.getSlot()
                + " (type " + event.getSlotType() + ")");
        event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClick2(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        ItemStack clickedItem = event.getCurrentItem();
        Player whoClicked = (Player) event.getWhoClicked();
        if (event.getClickedInventory() == whoClicked.getInventory()) {
            return;
        }

        if (!ItemStackUtil.isValid(event.getCurrentItem())) {
            return;
        }

        if (!event.getView().getTitle()
                .equals(CommonUtil.translateColors(this.plugin.getConfiguration().getString("kit-editor-title")))) {
            return;
        }

        Optional<BattleKit> optional =
                BattleKit.getKits(clickedItem).stream().filter(BattleKit::isEditable).findFirst();
        optional.ifPresent(kit -> {
            whoClicked.closeInventory();
            KitEditorManager.startEditing(whoClicked, kit);
        });
        event.setCancelled(true);
    }
}
