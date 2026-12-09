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

    public KitEditorListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent var1) {
        Player var2 = var1.getPlayer();
        if (KitEditorManager.isEditing(var2)) {
            var1.setCancelled(true);
        }
        if (var1.getAction().equals(Action.RIGHT_CLICK_BLOCK)) {
            if (var1.getClickedBlock().getType() == Material.ANVIL) {
                if (KitEditorManager.isEditing(var2)
                        && !this.plugin.getConfiguration().getBoolean("legacy-kit-editor")) {
                    KitEditorGUI.open(var2);
                } else if (this.plugin.getConfiguration().getBoolean("kit-editor-anvil")) {
                    this.plugin.getPlayerKitsHandler().openKitEditor(var2);
                }
            } else if (var1.getClickedBlock().getType().toString().contains("DOOR")
                    && KitEditorManager.isEditing(var2)) {
                KitEditorManager.leaveEditor(var2);
            } else if (var1.getClickedBlock().getType().toString().contains("CHEST")
                    && KitEditorManager.isEditing(var2)) {
                BattleKit var7 = KitEditorManager.getKitEditing(var2);
                if (var7 != null && var7.isChestAccess()) {
                    SoundManager.playSoundForPlayer(
                            var2, var1.getClickedBlock().getLocation(), "CHEST_OPEN", 1.0F, 0.6F);
                    Inventory var8 = Bukkit.createInventory(null, 45);
                    ItemStack[] var9 = (ItemStack[]) var7.getInv().clone();
                    var8.setContents(var9);
                    var2.openInventory(var8);
                }
            } else if (var1.getClickedBlock().getState() instanceof Sign
                    && KitEditorManager.isEditing(var2)) {
                Sign var3 = (Sign) var1.getClickedBlock().getState();
                if (var3.getLines() != null && var3.getLines().length > 0) {
                    if (var3.getLines()[0]
                            .toLowerCase()
                            .contains(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("kit-editor-save-sing-line-1")
                                            .toLowerCase())) {
                        BattleKit var4 = KitEditorManager.getKitEditing(var2);
                        ItemStack var5 = var4.getIcon().clone();
                        ItemMeta var6 = var5.getItemMeta();
                        var6.setDisplayName(KitEditorGUI.getKitDisplayName(var4, 1));
                        var5.setItemMeta(var6);
                        KitEditorManager.saveEditedKit(var2, var4, var4.getName() + "-1", var5);
                    } else if (var3.getLines()[0]
                            .toLowerCase()
                            .contains(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("kit-editor-leave-line-1")
                                            .toLowerCase())) {
                        KitEditorManager.leaveEditor(var2);
                    } else if (var3.getLines()[0]
                            .toLowerCase()
                            .contains(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("kit-editor-reset-kit-line-1")
                                            .toLowerCase())) {
                        KitEditorManager.resetKit(var2);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent var1) {
        if (var1.getFrom() != null
                && var1.getFrom().getWorld() != null
                && var1.getTo() != null
                && var1.getTo().getWorld() != null
                && KitEditorManager.isEditing(var1.getPlayer())
                && (!var1.getFrom().getWorld().getName().equals(var1.getTo().getWorld().getName())
                        || var1.getFrom().distanceSquared(var1.getTo()) > 9.0)) {
            KitEditorManager.leaveEditor(var1.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            Player var2 = (Player) var1.getWhoClicked();
            if (KitEditorManager.isEditing(var2)
                    && var1.getClickedInventory() == var2.getInventory()
                    && var1.getSlotType().equals(SlotType.ARMOR)
                    && !StrikePractice.getInstance()
                            .getConfiguration()
                            .getBoolean("kit-editor.allow-editing-armor")) {
                SPDebugger.debug(
                        "Prevented taking off armor in kit editor, slot "
                                + var1.getSlot()
                                + " (type "
                                + var1.getSlotType()
                                + ")");
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onInventoryClick2(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            ItemStack var2 = var1.getCurrentItem();
            Player var3 = (Player) var1.getWhoClicked();
            if (var1.getClickedInventory() != var3.getInventory()) {
                if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                    if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("kit-editor-title")))) {
                        Optional<BattleKit> var4 =
                                BattleKit.getKits(var2).stream()
                                        .filter(BattleKit::isEditable)
                                        .findFirst();
                        var4.ifPresent(
                                var1x -> {
                                    var3.closeInventory();
                                    KitEditorManager.startEditing(var3, var1x);
                                });
                        var1.setCancelled(true);
                    }
                }
            }
        }
    }
}
