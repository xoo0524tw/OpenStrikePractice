package ga.strikepractice.playerkits.kiteditor;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.juggernaut.Juggernaut;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class KitEditorGUI implements Listener {

    public static Map<UUID, KitEditorGUI.KitEditorSession> selectedKits = new HashMap<>();

    private final StrikePractice plugin;

    private final Map<UUID, String> renamingKits = new HashMap<>();

    public KitEditorGUI(StrikePractice var1) {
        this.plugin = var1;
    }

    public static void open(Player var0) {
        Inventory var1 = Bukkit.createInventory(null, 36, getTitle());
        int var2 = 0;
        BattleKit var3 = KitEditorManager.getKitEditing(var0);
        for (int var4 = 0; var4 < 10; var4++) {
            if (var4 % 2 == 0) {
                String var5 = var3.getName() + "-" + ++var2;
                BattleKit var6 =
                        StrikePractice.getInstance()
                                .getPlayerKitsHandler()
                                .getPlayerKits(var0)
                                .getEditedKit(var5);
                var1.setItem(var4, createActionItem("save", var6, var3, var2));
                if (var6 != null) {
                    var1.setItem(var4 + 9, createActionItem("load", var6, var3, var2));
                    var1.setItem(var4 + 18, createActionItem("rename", var6, var3, var2));
                    var1.setItem(var4 + 27, createActionItem("delete", var6, var3, var2));
                }
            }
        }
        var0.openInventory(var1);
    }

    private static ItemStack createActionItem(
            String var0, BattleKit var1, BattleKit var2, int var3) {
        StrikePractice var4 = StrikePractice.getInstance();
        String var5 = var4.getConfiguration().getString("kit-editor." + var0 + ".name");
        String var6 = var4.getConfiguration().getString("kit-editor." + var0 + ".item");
        if (var5 == null || var6 == null || Material.getMaterial(var6) == null) {
            Bukkit.getLogger().warning("Corrupted kit editor item: " + var0);
        }
        return ItemStackUtil.createItem(
                Material.getMaterial(var6),
                CommonUtil.translateColors(var5)
                        .replace(
                                "<kit>",
                                var1 != null
                                        ? var1.getFancyName()
                                        : getKitDisplayName(var2, var3)));
    }

    public static String getDefaultKitName(BattleKit var0) {
        String var1 =
                StrikePractice.getInstance().getConfiguration().getString("kit-editor.default-kit");
        return CommonUtil.translateColors(var1).replace("<kit>", var0.getFancyName());
    }

    public static String getKitDisplayName(BattleKit var0, int var1) {
        String var2 =
                StrikePractice.getInstance()
                        .getConfiguration()
                        .getString("kit-editor.kit-format")
                        .replace("<kit>", var0.getFancyName())
                        .replace("<number>", Integer.toString(var1));
        return CommonUtil.translateColors(var2);
    }

    private static String getTitle() {
        return CommonUtil.translateColors(
                StrikePractice.getInstance().getConfiguration().getString("kit-editor.title"));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getCurrentItem() != null
                && var1.getWhoClicked() instanceof Player
                && var1.getView().getTitle().equals(getTitle())) {
            Player var2 = (Player) var1.getWhoClicked();
            ItemStack var3 = var1.getCurrentItem();
            var1.setCancelled(true);
            if (var3.getItemMeta() != null && var3.getItemMeta().hasDisplayName()) {
                Material var4 = var3.getType();
                if (var4 == Material.HOPPER) {
                    BattleKit var5 =
                            this.plugin
                                    .getPlayerKitsHandler()
                                    .getPlayerKits(var2)
                                    .getEditedKit(this.getKitSlotKey(var2, var1.getSlot()));
                    var2.sendMessage(
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("kit-editor.delete.message")
                                            .replace("<kit>", var5.getFancyName())));
                    this.plugin
                            .getPlayerKitsHandler()
                            .getPlayerKits(var2)
                            .removeEditedKitIndex(this.getKitSlotKey(var2, var1.getSlot()));
                } else {
                    if (var4 == Material.NAME_TAG) {
                        this.renamingKits.put(
                                var2.getUniqueId(), this.getKitSlotKey(var2, var1.getSlot()));
                        var2.sendMessage(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("kit-editor.rename.message")));
                        var2.closeInventory();
                        return;
                    }
                    if (var4 == Material.CHEST) {
                        BattleKit var10 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getEditedKit(this.getKitSlotKey(var2, var1.getSlot()));
                        KitEditorManager.applyKitToInventory(var2, var10);
                    } else if (var4 == Material.ENCHANTED_BOOK) {
                        String var11 = this.getKitSlotKey(var2, var1.getSlot());
                        BattleKit var6 = KitEditorManager.getKitEditing(var2);
                        BattleKit var7 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getEditedKit(this.getKitSlotKey(var2, var1.getSlot()));
                        ItemStack var8 = var6.getIcon().clone();
                        ItemMeta var9 = var8.getItemMeta();
                        var9.setDisplayName(
                                var7 == null
                                        ? getKitDisplayName(var6, (var1.getSlot() % 9 + 2) / 2)
                                        : var7.getFancyName());
                        var8.setItemMeta(var9);
                        KitEditorManager.saveEditedKit(var2, var6, var11, var8);
                    }
                }
                open(var2);
            }
        }
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent var1) {
        UUID var2 = var1.getPlayer().getUniqueId();
        if (this.renamingKits.containsKey(var2)) {
            BattleKit var3 =
                    this.plugin
                            .getPlayerKitsHandler()
                            .getPlayerKits(var1.getPlayer())
                            .getEditedKit(this.renamingKits.get(var2));
            if (var3 != null) {
                if (var1.getMessage().length() > 32) {
                    var1.getPlayer()
                            .sendMessage(ChatColor.RED + "That's a long name! Try something else.");
                    return;
                }
                ItemMeta var4 = var3.getIcon().getItemMeta();
                var4.setDisplayName(
                        ChatColor.DARK_GREEN + CommonUtil.translateColors(var1.getMessage()));
                var3.getIcon().setItemMeta(var4);
                var1.getPlayer()
                        .sendMessage(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("kit-editor.rename.success")
                                                .replace("<kit>", var3.getFancyName())));
                var1.setCancelled(true);
            }
            this.renamingKits.remove(var2);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerPickupItem(PlayerPickupItemEvent var1) {
        ItemStack var2 = var1.getItem().getItemStack();
        if (var2.getType() == Material.ENCHANTED_BOOK
                && var2.hasItemMeta()
                && var2.getItemMeta().hasDisplayName()
                && !this.plugin.getConfiguration().getBoolean("do-not-prevent-book-pickup")) {
            var1.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent var1) {
        ItemStack var2 = var1.getItemDrop().getItemStack();
        if (var2.getType() == Material.ENCHANTED_BOOK
                && var2.hasItemMeta()
                && var2.getItemMeta().hasDisplayName()
                && !this.plugin.getConfiguration().getBoolean("do-not-prevent-book-drop")) {
            var1.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent var1) {
        if (var1.getItem() != null
                && var1.getItem().getType() == Material.ENCHANTED_BOOK
                && var1.getItem().getItemMeta() != null
                && var1.getItem().getItemMeta().hasDisplayName()) {
            if (var1.getAction() != Action.RIGHT_CLICK_AIR
                    && var1.getAction() != Action.RIGHT_CLICK_BLOCK) {
                return;
            }
            Player var2 = var1.getPlayer();
            this.selectKit(var2, var1.getItem().getItemMeta().getDisplayName());
            var1.setCancelled(true);
        }
    }

    private void selectKit(Player var1, String var2) {
        BattleKit[] var3 =
                this.plugin
                        .getPlayerKitsHandler()
                        .getPlayerKits(var1)
                        .getEditedKitByFancyName(var2);
        Fight var4 = AbstractFight.getCurrentFight(var1);
        KitEditorGUI.KitEditorSession var5 = selectedKits.get(var1.getUniqueId());
        if (var4 != null && (var5 == null || var5.fightRef != var4)) {
            BattleKit var10 =
                    var4.getKit() != null ? this.findMatchingKit(var4.getKit(), var3) : null;
            if (var10 == null && var2.equals(getDefaultKitName(var4.getKit()))) {
                var10 = var4.getKit();
            }
            if (var10 == null) {
                throw new NullPointerException("edited kit is null. Something bad happened");
            }
            selectedKits.put(
                    var1.getUniqueId(), new KitEditorGUI.KitEditorSession(var4, var10.getName()));
            BattleKit var11 = BattleKit.getCurrentKit(var1);
            if (var11 == null) {
                throw new NullPointerException("current kit is null. Something bad happened");
            }
            var11.giveKitStuff(var1, var10);
        } else {
            PvPEvent var6 = PvPEvent.getEvent(var1);
            if (var6 != null) {
                BattleKit var7 = BattleKit.getCurrentKit(var1);
                if (var7 == null) {
                    BattleKit var8 = var6.getKit();
                    if (var6 instanceof Juggernaut) {
                        Juggernaut var9 = (Juggernaut) var6;
                        if (var9.getJuggernautName() != null
                                && var9.getJuggernautName().equalsIgnoreCase(var1.getName())) {
                            var8 = var9.getJuggernautKit();
                        }
                    }
                    if (var2.equals(getDefaultKitName(var8))) {
                        var7 = var8;
                    }
                }
                selectedKits.put(
                        var1.getUniqueId(),
                        new KitEditorGUI.KitEditorSession(var4, var7.getName()));
                BattleKit var12 = BattleKit.getCurrentKit(var1);
                var12.giveKitStuff(var1, var7);
            } else {
                Bukkit.getLogger()
                        .warning(
                                var1.getName()
                                        + " tried to select a kit: not in valid fight or an event");
            }
        }
    }

    private BattleKit findMatchingKit(BattleKit var1, BattleKit[] var2) {
        String var3 = var1.getName();
        String var4 = var1.getMergedEditor();
        Pattern var5 = Pattern.compile("^(" + var3 + "-|" + var4 + "-)[0-9]$");
        var5.matcher("").matches();
        return Arrays.stream(var2)
                .filter(var1x -> var5.matcher(var1x.getName()).matches())
                .findAny()
                .orElse(null);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        UUID var2 = var1.getPlayer().getUniqueId();
        selectedKits.remove(var2);
        this.renamingKits.remove(var2);
    }

    private String getKitSlotKey(Player var1, int var2) {
        BattleKit var3 = KitEditorManager.getKitEditing(var1);
        return var3.getName() + "-" + (var2 % 9 + 2) / 2;
    }

    public static class KitEditorSession {

        private final WeakReference<Fight> fightRef;

        private final String kitName;

        public KitEditorSession(Fight var1, String var2) {
            this.fightRef = new WeakReference<>(var1);
            this.kitName = var2;
        }

        public Fight getFight() {
            return this.fightRef != null ? this.fightRef.get() : null;
        }

        public String getKitName() {
            return this.kitName;
        }

        @Override
        public String toString() {
            return "SelectedKitEntry{fight="
                    + this.fightRef
                    + ", kitSelected='"
                    + this.kitName
                    + 39
                    + 125;
        }
    }
}
