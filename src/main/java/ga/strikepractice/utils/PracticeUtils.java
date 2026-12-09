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

    public PracticeUtils(StrikePractice var1) {
        this.plugin = var1;
    }

    public String getInventoryTitle() {
        if (this.inventoryTitle == null) {
            this.inventoryTitle =
                    CommonUtil.translateColors(
                            this.plugin.getConfiguration().getString("inventory-title"));
        }
        return this.inventoryTitle;
    }

    public void openKitSelector(
            Player var1, InventoryHolder var2, BattleKitType var3, boolean var4) {
        this.openKitSelector(var1, var2, var3, var4, null);
    }

    public void openKitSelector(
            Player var1,
            InventoryHolder var2,
            BattleKitType var3,
            boolean var4,
            Predicate<BattleKit> var5) {
        int var6 = 0;
        ItemStack var7 = null;
        if (var4 && this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
            var6 = 1;
            var7 =
                    new ItemStack(
                            Material.getMaterial(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("kit-selector-editor-material")));
            ItemMeta var8 = var7.getItemMeta();
            var8.setDisplayName(
                    CommonUtil.translateColors(
                            this.plugin.getConfiguration().getString("kit-selector-editor-name")));
            var7.setItemMeta(var8);
        }
        boolean var13 =
                var4
                        && this.plugin.getConfiguration().getBoolean("custom-kit.enabled")
                        && PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT);
        Inventory var9 =
                Bukkit.createInventory(
                        var2,
                        this.getKitSelectorSize(var13, false, var3, var6),
                        this.getInventoryTitle());
        if (var13) {
            BattleKit var10 = this.plugin.getPlayerKitsHandler().getPlayerKits(var1).getCustomKit();
            if (var10 != null && var10.getIcon() != null) {
                var9.addItem(new ItemStack[] {var10.getIcon()});
            }
        }
        for (BattleKit var11 : this.plugin.kits) {
            if (var11.getIcon() != null && !var11.isElo()) {
                Set var12 = var11.getKitTypes();
                if ((var3 == null
                                || var12 != null
                                        && (var12.contains(var3)
                                                || var4 && var12.contains(BattleKitType.ANY)))
                        && (var5 == null || var5.test(var11))) {
                    var9.addItem(new ItemStack[] {var11.getIcon()});
                }
            }
        }
        if (var7 != null) {
            var9.setItem(var9.getSize() - 1, var7);
        }
        var1.openInventory(var9);
    }

    public void openKitSelector(Player var1, InventoryHolder var2, BattleKitType var3) {
        this.openKitSelector(var1, var2, var3, true);
    }

    public void lobby(Player var1) {
        this.lobby(var1, false);
    }

    public void lobby(final Player var1, boolean var2) {
        if (this.plugin.getConfiguration().getBoolean("disable-lobby-teleport")) {
            SPDebugger.debug(
                    "Lobby teleport is disabled, not teleporting " + var1.getName() + " to lobby.");
        } else {
            Location var3 = this.getLobby();
            if (!var2
                    || var3 != null && var3.getWorld() != null && Teleporter.teleport(var1, var3)) {
                var1.setFallDistance(0.0F);
                var1.setVelocity(new Vector(0, 0, 0));
                Teleporter.teleport(var1, var3);
                var1.updateInventory();
                if (!StrikePractice.disabling) {
                    try {
                        (new BukkitRunnable() {

                                    public void run() {
                                        if (!PracticeUtils.this
                                                        .plugin
                                                        .getSpectatorHandler()
                                                        .isSpectator(var1)
                                                && !AbstractFight.isInFight(var1)) {
                                            PracticeUtils.this.giveSpawnItems(var1);
                                        }
                                    }
                                })
                                .runTaskLaterAsynchronously(this.plugin, 2L);
                    } catch (Exception var5) {
                        var5.printStackTrace();
                        this.giveSpawnItems(var1);
                    }
                }
            } else {
                var1.kickPlayer(
                        "[StrikePractice]\nAn error occurred and you were kicked to prevent bugs.\nYou may login again.");
            }
        }
    }

    public Location getLobby() {
        Location var1 = this.resolveLobby();
        if (var1 == null || var1.getWorld() == null) {
            Bukkit.getLogger()
                    .warning("StrikePractice lobby is not set. Set with /sprac setlobby!!!!!!");
        }
        return var1;
    }

    private Location resolveLobby() {
        if (this.lobbyLocation != null) {
            return this.lobbyLocation.clone();
        }
        String var1 = this.plugin.getConfiguration().getString("lobby");
        if (var1 != null) {
            this.lobbyLocation = SerializableLocation.fromString(var1).toLocation();
            if (this.lobbyLocation != null) {
                return this.lobbyLocation.clone();
            }
        }
        return ((World) Bukkit.getWorlds().get(0)).getSpawnLocation();
    }

    public void updateLobby() {
        String var1 = this.plugin.getConfiguration().getString("lobby");
        if (var1 != null) {
            this.lobbyLocation = SerializableLocation.fromString(var1).toLocation();
        }
    }

    public void giveSpawnItems(Player var1) {
        if (Bukkit.getPlayer(var1.getUniqueId()) != null
                && !PlayerInventory.isInventoryModDisabled()) {
            Scheduler.ensureMainThread(
                    () -> {
                        this.plugin.clear(var1, false, false);
                        Party var2 = Party.getParty(var1);
                        boolean var3 = var2 != null;
                        boolean var4 =
                                var1.hasMetadata("StrikePracticeWaitingQueue")
                                        || var1.hasMetadata("StrikePracticeWaiting2v2Queue");
                        boolean var5 = var2 != null && var2.getOwner().equals(var1.getName());
                        for (SpawnItem var7 : this.plugin.spawnItems) {
                            if (!var7.hasPermission() || var1.hasPermission(var7.getPermission())) {
                                if (var7.isQueue() == var4 && !var3 && !var7.isParty()) {
                                    var1.getInventory().setItem(var7.getSlot(), var7.getItem());
                                } else if (var3 && var7.isParty()) {
                                    if (var7.isQueue()) {
                                        if (var4 && var5) {
                                            var1.getInventory()
                                                    .setItem(var7.getSlot(), var7.getItem());
                                        }
                                    } else if ((!var5 || !var4)
                                            && (var5 || !var7.isPartyOwnerOnly())) {
                                        var1.getInventory().setItem(var7.getSlot(), var7.getItem());
                                    }
                                }
                            }
                        }
                        if (this.plugin.getRematchItem() != null
                                && !var1.hasMetadata("StrikePracticeWaitingQueue")) {
                            long var11 = this.plugin.getRematchItem().getRemoveAfterMs() * 1000L;
                            if (System.currentTimeMillis()
                                            - this.plugin.getRematchItem().getRematchTimestamp(var1)
                                    < var11 - 2000L) {
                                ItemStack var8 =
                                        this.plugin.getRematchItem().createRematchItem(var1);
                                int var9 = this.plugin.getRematchItem().getSlot();
                                var1.getInventory().setItem(var9, var8);
                                UUID var10 = var1.getUniqueId();
                                if (var11 < 1200000L) {
                                    Scheduler.runLater(
                                            () -> {
                                                this.plugin
                                                        .getRematchItem()
                                                        .getRematchTimestamps()
                                                        .remove(var10);
                                                if (AbstractFight.getCurrentFight(var1) == null
                                                        && !KitEditorManager.isEditing(var1)
                                                        && !PvPEvent.isInEvent(var1)
                                                        && !this.plugin
                                                                .getSpectatorHandler()
                                                                .isSpectator(var1)) {
                                                    this.giveSpawnItems(var1);
                                                }
                                            },
                                            var11 / 50L);
                                }
                            }
                        }
                        var1.updateInventory();
                        if (this.plugin.getPlayerHider() != null) {
                            Scheduler.runSync(
                                    () -> this.plugin.getPlayerHider().updateVisibility(var1));
                        }
                    });
        }
    }

    public int getKitSelectorSize(boolean var1, boolean var2, BattleKitType var3) {
        int var4 = 0;
        int var5 = 0;
        for (BattleKit var7 : this.plugin.kits) {
            if (var7 != null
                    && var7.getIcon() != null
                    && var7.getKitTypes() != null
                    && (var7.getKitTypes().contains(BattleKitType.ANY)
                            || var7.getKitTypes().contains(var3))) {
                if (var7.isElo()) {
                    var5++;
                } else {
                    var4++;
                }
            }
        }
        return this.calculateInventorySize(var1, var2, var4, var5);
    }

    public int getKitSelectorSize(boolean var1, boolean var2, int var3) {
        int var4 = var3;
        int var5 = 0;
        for (BattleKit var7 : this.plugin.kits) {
            if (var7 != null && var7.getIcon() != null && var7.getKitTypes() != null) {
                if (var7.isElo()) {
                    var5++;
                } else {
                    var4++;
                }
            }
        }
        return this.calculateInventorySize(var1, var2, var4, var5);
    }

    public int getKitSelectorSize(boolean var1, boolean var2, BattleKitType var3, int var4) {
        int var5 = var4;
        int var6 = 0;
        for (BattleKit var8 : this.plugin.kits) {
            if (var8 != null && var8.getIcon() != null) {
                Set var9 = var8.getKitTypes();
                if (var3 == null
                        || var9 != null
                                && (var9.contains(BattleKitType.ANY) || var9.contains(var3))) {
                    if (var8.isElo()) {
                        var6++;
                    } else {
                        var5++;
                    }
                }
            }
        }
        return this.calculateInventorySize(var1, var2, var5, var6);
    }

    public int getKitSelectorSize(boolean var1, boolean var2) {
        int var3 = 0;
        int var4 = 0;
        for (BattleKit var6 : this.plugin.kits) {
            if (var6 != null && var6.getIcon() != null && var6.getKitTypes() != null) {
                if (var6.isElo()) {
                    var4++;
                } else {
                    var3++;
                }
            }
        }
        return this.calculateInventorySize(var1, var2, var3, var4);
    }

    public int getEditableKitSelectorSize(boolean var1, boolean var2, boolean var3) {
        int var4 = 0;
        int var5 = 0;
        for (BattleKit var7 : this.plugin.kits) {
            if (var7 != null
                    && var7.getIcon() != null
                    && var7.getKitTypes() != null
                    && (var3 && var7.isEditable() || !var3 && !var7.isEditable())) {
                if (var7.isElo()) {
                    var5++;
                } else {
                    var4++;
                }
            }
        }
        return this.calculateInventorySize(var1, var2, var4, var5);
    }

    private int calculateInventorySize(boolean var1, boolean var2, int var3, int var4) {
        if (var2) {
            var3 += var4;
        }
        if (var1) {
            var3++;
        }
        if (var3 <= 9) {
            return 9;
        } else if (var3 <= 18) {
            return 18;
        } else if (var3 <= 27) {
            return 27;
        } else if (var3 <= 36) {
            return 36;
        } else {
            return var3 <= 45 ? 45 : 54;
        }
    }

    public int getKitSelectorSize(
            boolean var1, boolean var2, boolean var3, BattleKitType var4, int var5) {
        int var6 = var5;
        int var7 = 0;
        for (BattleKit var9 : this.plugin.kits) {
            if (var9 != null
                    && var9.getIcon() != null
                    && var9.getKitTypes() != null
                    && (var9.getKitTypes().contains(BattleKitType.ANY)
                            || var9.getKitTypes().contains(var4))) {
                if (var9.isElo()) {
                    var7++;
                } else if (!var3) {
                    var6++;
                }
            }
        }
        return this.calculateInventorySize(var1, var2, var6, var7);
    }

    public int getEditorInventorySize(int var1) {
        int var2 = var1;
        for (BattleKit var4 : this.plugin.kits) {
            if (var4.isEditable() && var4.getMergedEditor() == null && var4.getIcon() != null) {
                var2++;
            }
        }
        if (var2 <= 9) {
            return 9;
        } else if (var2 <= 18) {
            return 18;
        } else if (var2 <= 27) {
            return 27;
        } else if (var2 <= 36) {
            return 36;
        } else {
            return var2 <= 45 ? 45 : 54;
        }
    }

    public int roundInventorySize(int var1) {
        if (var1 <= 9) {
            return 9;
        } else if (var1 <= 18) {
            return 18;
        } else if (var1 <= 27) {
            return 27;
        } else if (var1 <= 36) {
            return 36;
        } else {
            return var1 <= 45 ? 45 : 54;
        }
    }
}
