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

    public KitEditorGUI(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public static void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 36, getTitle());
        int count = 0;
        BattleKit kitEditing = KitEditorManager.getKitEditing(player);
        for (int index = 0; index < 10; index++) {
            if (index % 2 == 0) {
                String kitName = kitEditing.getName() + "-" + ++count;
                BattleKit kit = StrikePractice.getInstance().getPlayerKitsHandler()
                        .getPlayerKits(player).getEditedKit(kitName);
                inventory.setItem(index, createActionItem("save", kit, kitEditing, count));
                if (kit != null) {
                    inventory.setItem(index + 9, createActionItem("load", kit, kitEditing, count));
                    inventory.setItem(index + 18, createActionItem("rename", kit, kitEditing, count));
                    inventory.setItem(index + 27, createActionItem("delete", kit, kitEditing, count));
                }
            }
        }
        player.openInventory(inventory);
    }

    private static ItemStack createActionItem(String action, BattleKit kit, BattleKit displayKit, int slot) {
        StrikePractice plugin = StrikePractice.getInstance();
        String kitEditor = plugin.getConfiguration().getString("kit-editor." + action + ".name");
        String configuredLabel = plugin.getConfiguration().getString("kit-editor." + action + ".item");
        if (kitEditor == null || configuredLabel == null || Material.getMaterial(configuredLabel) == null) {
            Bukkit.getLogger().warning("Corrupted kit editor item: " + action);
        }
        return ItemStackUtil.createItem(Material.getMaterial(configuredLabel), CommonUtil.translateColors(kitEditor)
                .replace("<kit>", kit != null ? kit.getFancyName() : getKitDisplayName(displayKit, slot)));
    }

    public static String getDefaultKitName(BattleKit kit) {
        String kitEditorDefaultKit =
                StrikePractice.getInstance().getConfiguration().getString("kit-editor.default-kit");
        return CommonUtil.translateColors(kitEditorDefaultKit).replace("<kit>", kit.getFancyName());
    }

    public static String getKitDisplayName(BattleKit kit, int slot) {
        String kitEditorKitFormat = StrikePractice.getInstance().getConfiguration()
                .getString("kit-editor.kit-format").replace("<kit>", kit.getFancyName())
                .replace("<number>", Integer.toString(slot));
        return CommonUtil.translateColors(kitEditorKitFormat);
    }

    private static String getTitle() {
        return CommonUtil.translateColors(
                StrikePractice.getInstance().getConfiguration().getString("kit-editor.title"));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getCurrentItem() != null && event.getWhoClicked() instanceof Player
                && event.getView().getTitle().equals(getTitle()))) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        event.setCancelled(true);
        if (!(clickedItem.getItemMeta() != null && clickedItem.getItemMeta().hasDisplayName())) {
            return;
        }

        Material type = clickedItem.getType();
        if (type == Material.HOPPER) {
            BattleKit kit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked)
                    .getEditedKit(this.getKitSlotKey(whoClicked, event.getSlot()));
            whoClicked.sendMessage(CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("kit-editor.delete.message").replace("<kit>", kit.getFancyName())));
            this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked)
                    .removeEditedKitIndex(this.getKitSlotKey(whoClicked, event.getSlot()));
        } else {
            if (type == Material.NAME_TAG) {
                this.renamingKits.put(whoClicked.getUniqueId(), this.getKitSlotKey(whoClicked, event.getSlot()));
                whoClicked.sendMessage(CommonUtil.translateColors(this.plugin.getConfiguration()
                        .getString("kit-editor.rename.message")));
                whoClicked.closeInventory();
                return;
            }
            if (type == Material.CHEST) {
                BattleKit kit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked)
                        .getEditedKit(this.getKitSlotKey(whoClicked, event.getSlot()));
                KitEditorManager.applyKitToInventory(whoClicked, kit);
            } else if (type == Material.ENCHANTED_BOOK) {
                String slotKey = this.getKitSlotKey(whoClicked, event.getSlot());
                BattleKit kitEditing = KitEditorManager.getKitEditing(whoClicked);
                BattleKit kit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked)
                        .getEditedKit(this.getKitSlotKey(whoClicked, event.getSlot()));
                ItemStack icon = kitEditing.getIcon().clone();
                ItemMeta meta = icon.getItemMeta();
                meta.setDisplayName(kit == null ? getKitDisplayName(kitEditing, (event.getSlot() % 9 + 2) / 2)
                        : kit.getFancyName());
                icon.setItemMeta(meta);
                KitEditorManager.saveEditedKit(whoClicked, kitEditing, slotKey, icon);
            }
        }
        open(whoClicked);
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        if (!this.renamingKits.containsKey(playerId)) {
            return;
        }

        BattleKit kit = this.plugin.getPlayerKitsHandler().getPlayerKits(event.getPlayer())
                .getEditedKit(this.renamingKits.get(playerId));
        if (kit != null) {
            if (event.getMessage().length() > 32) {
                event.getPlayer().sendMessage(ChatColor.RED + "That's a long name! Try something else.");
                return;
            }
            ItemMeta meta = kit.getIcon().getItemMeta();
            meta.setDisplayName(ChatColor.DARK_GREEN + CommonUtil.translateColors(event.getMessage()));
            kit.getIcon().setItemMeta(meta);
            event.getPlayer().sendMessage(CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("kit-editor.rename.success").replace("<kit>", kit.getFancyName())));
            event.setCancelled(true);
        }
        this.renamingKits.remove(playerId);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerPickupItem(PlayerPickupItemEvent event) {
        ItemStack itemStack = event.getItem().getItemStack();
        if (itemStack.getType() == Material.ENCHANTED_BOOK && itemStack.hasItemMeta()
                && itemStack.getItemMeta().hasDisplayName()
                && !this.plugin.getConfiguration().getBoolean("do-not-prevent-book-pickup")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        ItemStack itemStack = event.getItemDrop().getItemStack();
        if (itemStack.getType() == Material.ENCHANTED_BOOK && itemStack.hasItemMeta()
                && itemStack.getItemMeta().hasDisplayName()
                && !this.plugin.getConfiguration().getBoolean("do-not-prevent-book-drop")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!(event.getItem() != null && event.getItem().getType() == Material.ENCHANTED_BOOK
                && event.getItem().getItemMeta() != null && event.getItem().getItemMeta().hasDisplayName())) {
            return;
        }

        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        this.selectKit(player, event.getItem().getItemMeta().getDisplayName());
        event.setCancelled(true);
    }

    private void selectKit(Player player, String kitName) {
        BattleKit[] kits = this.plugin.getPlayerKitsHandler().getPlayerKits(player)
                .getEditedKitByFancyName(kitName);
        Fight fight = AbstractFight.getCurrentFight(player);
        KitEditorGUI.KitEditorSession kitEditorSession = selectedKits.get(player.getUniqueId());
        if (fight != null && (kitEditorSession == null || kitEditorSession.fightRef != fight)) {
            BattleKit kit = fight.getKit() != null ? this.findMatchingKit(fight.getKit(), kits) : null;
            if (kit == null && kitName.equals(getDefaultKitName(fight.getKit()))) {
                kit = fight.getKit();
            }
            if (kit == null) {
                throw new NullPointerException("edited kit is null. Something bad happened");
            }
            selectedKits.put(player.getUniqueId(), new KitEditorGUI.KitEditorSession(fight, kit.getName()));
            BattleKit currentKit = BattleKit.getCurrentKit(player);
            if (currentKit == null) {
                throw new NullPointerException("current kit is null. Something bad happened");
            }
            currentKit.giveKitStuff(player, kit);
        } else {
            PvPEvent event = PvPEvent.getEvent(player);
            if (event != null) {
                BattleKit currentKit = BattleKit.getCurrentKit(player);
                if (currentKit == null) {
                    BattleKit kit = event.getKit();
                    if (event instanceof Juggernaut) {
                        Juggernaut juggernaut = (Juggernaut) event;
                        if (juggernaut.getJuggernautName() != null && juggernaut.getJuggernautName()
                                .equalsIgnoreCase(player.getName())) {
                            kit = juggernaut.getJuggernautKit();
                        }
                    }
                    if (kitName.equals(getDefaultKitName(kit))) {
                        currentKit = kit;
                    }
                }
                selectedKits.put(player.getUniqueId(),
                        new KitEditorGUI.KitEditorSession(fight, currentKit.getName()));
                BattleKit selectedKit = BattleKit.getCurrentKit(player);
                selectedKit.giveKitStuff(player, currentKit);
            } else {
                Bukkit.getLogger().warning(player.getName()
                        + " tried to select a kit: not in valid fight or an event");
            }
        }
    }

    private BattleKit findMatchingKit(BattleKit kit, BattleKit[] kits) {
        String name = kit.getName();
        String mergedEditor = kit.getMergedEditor();
        Pattern pattern = Pattern.compile("^(" + name + "-|" + mergedEditor + "-)[0-9]$");
        pattern.matcher("").matches();
        return Arrays.stream(kits).filter(candidateKit -> pattern.matcher(candidateKit.getName()).matches())
                .findAny().orElse(null);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        selectedKits.remove(playerId);
        this.renamingKits.remove(playerId);
    }

    private String getKitSlotKey(Player player, int slot) {
        BattleKit kitEditing = KitEditorManager.getKitEditing(player);
        return kitEditing.getName() + "-" + (slot % 9 + 2) / 2;
    }

    public static class KitEditorSession {
        private final WeakReference<Fight> fightRef;
        private final String kitName;

        public KitEditorSession(Fight fight, String kitName) {
            this.fightRef = new WeakReference<>(fight);
            this.kitName = kitName;
        }

        public Fight getFight() {
            return this.fightRef != null ? this.fightRef.get() : null;
        }

        public String getKitName() {
            return this.kitName;
        }

        @Override
        public String toString() {
            return "SelectedKitEntry{fight=" + this.fightRef + ", kitSelected='" + this.kitName + '\'' + '}';
        }
    }
}
