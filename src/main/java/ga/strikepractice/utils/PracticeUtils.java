package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.spawnitems.SpawnItem;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public class PracticeUtils {
    public static String lastLobby;
    private final StrikePractice plugin;
    private Location lobbyLocation;
    public double lobbyY;
    private String inventoryTitle;

    public PracticeUtils(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public String getInventoryTitle() {
        if (this.inventoryTitle == null) {
            this.inventoryTitle =
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("inventory-title"));
        }
        return this.inventoryTitle;
    }

    public void openKitSelector(Player player, InventoryHolder inventoryHolder,
            BattleKitType battleKitType, boolean includeKitEditor) {
        this.openKitSelector(player, inventoryHolder, battleKitType, includeKitEditor, null);
    }

    public void openKitSelector(Player player, InventoryHolder inventoryHolder,
            BattleKitType battleKitType, boolean includeKitEditor, Predicate<BattleKit> predicate) {
        int extraSlots = 0;
        ItemStack item = null;
        if (includeKitEditor && this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
            extraSlots = 1;
            item = new ItemStack(Material.getMaterial(this.plugin.getConfiguration()
                    .getString("kit-selector-editor-material")));
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(CommonUtil.translateColors(
                    this.plugin.getConfiguration().getString("kit-selector-editor-name")));
            item.setItemMeta(meta);
        }
        boolean customKitEnabled = includeKitEditor
                && this.plugin.getConfiguration().getBoolean("custom-kit.enabled")
                && PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT);
        Inventory inventory = Bukkit.createInventory(inventoryHolder,
                this.getKitSelectorSize(customKitEnabled, false, battleKitType, extraSlots),
                this.getInventoryTitle());
        if (customKitEnabled) {
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
            if (customKit != null && customKit.getIcon() != null) {
                inventory.addItem(new ItemStack[] {customKit.getIcon()});
            }
        }
        for (BattleKit kit : this.plugin.kits) {
            if (kit.getIcon() != null && !kit.isElo()) {
                Set kitTypes = kit.getKitTypes();
                if ((battleKitType == null || kitTypes != null && (kitTypes.contains(battleKitType)
                        || includeKitEditor && kitTypes.contains(BattleKitType.ANY)))
                        && (predicate == null || predicate.test(kit))) {
                    inventory.addItem(new ItemStack[] {kit.getIcon()});
                }
            }
        }
        if (item != null) {
            inventory.setItem(inventory.getSize() - 1, item);
        }
        player.openInventory(inventory);
    }

    public void openKitSelector(Player player, InventoryHolder inventoryHolder, BattleKitType battleKitType) {
        this.openKitSelector(player, inventoryHolder, battleKitType, true);
    }

    public void lobby(Player player) {
        this.lobby(player, false);
    }

    public void lobby(final Player player, boolean teleportToLobby) {
        if (this.plugin.getConfiguration().getBoolean("disable-lobby-teleport")) {
            SPDebugger.debug("Lobby teleport is disabled, not teleporting " + player.getName() + " to lobby.");
        } else {
            Location lobby = this.getLobby();
            if (!teleportToLobby || lobby != null && lobby.getWorld() != null
                    && Teleporter.teleport(player, lobby)) {
                player.setFallDistance(0.0F);
                player.setVelocity(new Vector(0, 0, 0));
                Teleporter.teleport(player, lobby);
                player.updateInventory();
                if (StrikePractice.disabling) {
                    return;
                }

                try {
                    (new BukkitRunnable() {
                        public void run() {
                            if (!PracticeUtils.this.plugin.getSpectatorHandler()
                                    .isSpectator(player) && !AbstractFight.isInFight(player)) {
                                PracticeUtils.this.giveSpawnItems(player);
                            }
                        }
                    }).runTaskLaterAsynchronously(this.plugin, 2L);
                } catch (Exception failure) {
                    failure.printStackTrace();
                    this.giveSpawnItems(player);
                }
            } else {
                player.kickPlayer(
                        "[StrikePractice]\nAn error occurred and you were kicked to prevent bugs.\nYou may login again.");
            }
        }
    }

    public Location getLobby() {
        Location lobby = this.resolveLobby();
        if (lobby == null || lobby.getWorld() == null) {
            Bukkit.getLogger().warning("StrikePractice lobby is not set. Set with /sprac setlobby!!!!!!");
        }
        return lobby;
    }

    private Location resolveLobby() {
        if (this.lobbyLocation != null) {
            return this.lobbyLocation.clone();
        }
        String lobby = this.plugin.getConfiguration().getString("lobby");
        if (lobby != null) {
            this.lobbyLocation = SerializableLocation.fromString(lobby).toLocation();
            if (this.lobbyLocation != null) {
                return this.lobbyLocation.clone();
            }
        }
        return ((World) Bukkit.getWorlds().get(0)).getSpawnLocation();
    }

    public void updateLobby() {
        String lobby = this.plugin.getConfiguration().getString("lobby");
        if (lobby != null) {
            this.lobbyLocation = SerializableLocation.fromString(lobby).toLocation();
        }
    }

    public void giveSpawnItems(Player player) {
        if (!(Bukkit.getPlayer(player.getUniqueId()) != null && !PlayerInventory.isInventoryModDisabled())) {
            return;
        }

        Scheduler.ensureMainThread(() -> {
            this.plugin.clear(player, false, false);
            Party party = Party.getParty(player);
            boolean hasMatch = party != null;
            boolean hasMetadata = player.hasMetadata("StrikePracticeWaitingQueue")
                    || player.hasMetadata("StrikePracticeWaiting2v2Queue");
            boolean partyOwner = party != null && party.getOwner().equals(player.getName());
            for (SpawnItem spawnItem : this.plugin.spawnItems) {
                if (!spawnItem.hasPermission() || player.hasPermission(spawnItem.getPermission())) {
                    if (spawnItem.isQueue() == hasMetadata && !hasMatch && !spawnItem.isParty()) {
                        player.getInventory().setItem(spawnItem.getSlot(), spawnItem.getItem());
                    } else if (hasMatch && spawnItem.isParty()) {
                        if (spawnItem.isQueue()) {
                            if (hasMetadata && partyOwner) {
                                player.getInventory().setItem(spawnItem.getSlot(), spawnItem.getItem());
                            }
                        } else if ((!partyOwner || !hasMetadata) && (partyOwner || !spawnItem.isPartyOwnerOnly())) {
                            player.getInventory().setItem(spawnItem.getSlot(), spawnItem.getItem());
                        }
                    }
                }
            }
            if (this.plugin.getRematchItem() != null && !player.hasMetadata("StrikePracticeWaitingQueue")) {
                long rematchType = this.plugin.getRematchItem().getRemoveAfterMs() * 1000L;
                if (System.currentTimeMillis() - this.plugin.getRematchItem().getRematchTimestamp(player)
                        < rematchType - 2000L) {
                    ItemStack rematchItem = this.plugin.getRematchItem().createRematchItem(player);
                    int slot = this.plugin.getRematchItem().getSlot();
                    player.getInventory().setItem(slot, rematchItem);
                    UUID playerId = player.getUniqueId();
                    if (rematchType < 1200000L) {
                        Scheduler.runLater(() -> {
                            this.plugin.getRematchItem().getRematchTimestamps().remove(playerId);
                            if (AbstractFight.getCurrentFight(player) == null
                                    && !KitEditorManager.isEditing(player) && !PvPEvent.isInEvent(player)
                                    && !this.plugin.getSpectatorHandler().isSpectator(player)) {
                                this.giveSpawnItems(player);
                            }
                        },
                        rematchType / 50L);
                    }
                }
            }
            player.updateInventory();
            if (this.plugin.getPlayerHider() != null) {
                Scheduler.runSync(() -> this.plugin.getPlayerHider().updateVisibility(player));
            }
        });
    }

    public int getKitSelectorSize(boolean includeExtraSlot, boolean includeRanked, BattleKitType battleKitType) {
        int baseCount = 0;
        int rankedCount = 0;
        for (BattleKit kit : this.plugin.kits) {
            if (kit != null && kit.getIcon() != null && kit.getKitTypes() != null
                    && (kit.getKitTypes().contains(BattleKitType.ANY)
                    || kit.getKitTypes().contains(battleKitType))) {
                if (kit.isElo()) {
                    rankedCount++;
                } else {
                    baseCount++;
                }
            }
        }
        return this.calculateInventorySize(includeExtraSlot, includeRanked, baseCount, rankedCount);
    }

    public int getKitSelectorSize(boolean includeExtraSlot, boolean includeRanked, int extraSlots) {
        int baseCount = extraSlots;
        int rankedCount = 0;
        for (BattleKit kit : this.plugin.kits) {
            if (kit != null && kit.getIcon() != null && kit.getKitTypes() != null) {
                if (kit.isElo()) {
                    rankedCount++;
                } else {
                    baseCount++;
                }
            }
        }
        return this.calculateInventorySize(includeExtraSlot, includeRanked, baseCount, rankedCount);
    }

    public int getKitSelectorSize(boolean includeExtraSlot, boolean includeRanked,
            BattleKitType battleKitType, int extraSlots) {
        int baseCount = extraSlots;
        int rankedCount = 0;
        for (BattleKit kit : this.plugin.kits) {
            if (kit != null && kit.getIcon() != null) {
                Set kitTypes = kit.getKitTypes();
                if (battleKitType == null || kitTypes != null && (kitTypes.contains(BattleKitType.ANY)
                        || kitTypes.contains(battleKitType))) {
                    if (kit.isElo()) {
                        rankedCount++;
                    } else {
                        baseCount++;
                    }
                }
            }
        }
        return this.calculateInventorySize(includeExtraSlot, includeRanked, baseCount, rankedCount);
    }

    public int getKitSelectorSize(boolean includeExtraSlot, boolean includeRanked) {
        int baseCount = 0;
        int rankedCount = 0;
        for (BattleKit kit : this.plugin.kits) {
            if (kit != null && kit.getIcon() != null && kit.getKitTypes() != null) {
                if (kit.isElo()) {
                    rankedCount++;
                } else {
                    baseCount++;
                }
            }
        }
        return this.calculateInventorySize(includeExtraSlot, includeRanked, baseCount, rankedCount);
    }

    public int getEditableKitSelectorSize(boolean includeExtraSlot, boolean includeRanked, boolean editable) {
        int baseCount = 0;
        int rankedCount = 0;
        for (BattleKit kit : this.plugin.kits) {
            if (kit != null && kit.getIcon() != null && kit.getKitTypes() != null
                    && (editable && kit.isEditable() || !editable && !kit.isEditable())) {
                if (kit.isElo()) {
                    rankedCount++;
                } else {
                    baseCount++;
                }
            }
        }
        return this.calculateInventorySize(includeExtraSlot, includeRanked, baseCount, rankedCount);
    }

    private int calculateInventorySize(
            boolean includeExtraSlot, boolean includeRanked, int kitCount, int additionalCount) {
        if (includeRanked) {
            kitCount += additionalCount;
        }
        if (includeExtraSlot) {
            kitCount++;
        }
        if (kitCount <= 9) {
            return 9;
        }
        if (kitCount <= 18) {
            return 18;
        }
        if (kitCount <= 27) {
            return 27;
        }
        if (kitCount <= 36) {
            return 36;
        }
        return kitCount <= 45 ? 45 : 54;
    }

    public int getKitSelectorSize(boolean includeExtraSlot, boolean includeRanked,
            boolean rankedOnly, BattleKitType battleKitType, int extraSlots) {
        int baseCount = extraSlots;
        int rankedCount = 0;
        for (BattleKit kit : this.plugin.kits) {
            if (kit != null && kit.getIcon() != null && kit.getKitTypes() != null
                    && (kit.getKitTypes().contains(BattleKitType.ANY)
                    || kit.getKitTypes().contains(battleKitType))) {
                if (kit.isElo()) {
                    rankedCount++;
                } else if (!rankedOnly) {
                    baseCount++;
                }
            }
        }
        return this.calculateInventorySize(includeExtraSlot, includeRanked, baseCount, rankedCount);
    }

    public int getEditorInventorySize(int kitCount) {
        int count = kitCount;
        for (BattleKit kit : this.plugin.kits) {
            if (kit.isEditable() && kit.getMergedEditor() == null && kit.getIcon() != null) {
                count++;
            }
        }
        if (count <= 9) {
            return 9;
        }
        if (count <= 18) {
            return 18;
        }
        if (count <= 27) {
            return 27;
        }
        if (count <= 36) {
            return 36;
        }
        return count <= 45 ? 45 : 54;
    }

    public int roundInventorySize(int size) {
        if (size <= 9) {
            return 9;
        }
        if (size <= 18) {
            return 18;
        }
        if (size <= 27) {
            return 27;
        }
        if (size <= 36) {
            return 36;
        }
        return size <= 45 ? 45 : 54;
    }
}
