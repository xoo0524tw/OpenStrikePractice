package ga.strikepractice.playerkits;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.DefaultBattleKit;
import ga.strikepractice.data.flatfile.PlayerDataFile;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import java.util.ArrayList;
import java.util.UUID;

public class PlayerKitsManager {

    private final StrikePractice plugin;

    public static String PLAYERKITS_META = "StrikePracticePlayerKits";

    public PlayerKitsManager(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean openCustomKit(Player var1) {
        if (var1.hasMetadata("StrikePracticeLoadingPlayerData")) {
            this.plugin.sendMessage(var1, "data-not-loaded");
            return false;
        }
        Inventory var2 =
                Bukkit.createInventory(
                        null,
                        54,
                        CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("custom-kit.main-title")));
        this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var1);
        BattleKit var3 = this.plugin.getPlayerKitsHandler().getPlayerKits(var1).getCustomKit();
        String var4 =
                CommonUtil.translateColors(
                        this.plugin.getConfiguration().getString("custom-kit.air"));
        if (PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT_ARMOR)) {
            if (ItemStackUtil.isValid(var3.getHelmet())) {
                var2.setItem(0, var3.getHelmet());
            } else {
                var2.setItem(
                        0, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, var4, (byte) 1));
            }
            if (ItemStackUtil.isValid(var3.getChestplate())) {
                var2.setItem(1, var3.getChestplate());
            } else {
                var2.setItem(
                        1, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, var4, (byte) 1));
            }
            if (ItemStackUtil.isValid(var3.getLeggings())) {
                var2.setItem(2, var3.getLeggings());
            } else {
                var2.setItem(
                        2, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, var4, (byte) 1));
            }
            if (ItemStackUtil.isValid(var3.getBoots())) {
                var2.setItem(3, var3.getBoots());
            } else {
                var2.setItem(
                        3, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, var4, (byte) 1));
            }
        }
        var2.setItem(4, var3.getIcon());
        if (var2.getItem(4) == null) {
            Material var5 =
                    Material.getMaterial(
                            this.plugin.getConfiguration().getString("custom-kit.icon-material"));
            if (var5 != null) {
                var3.setIcon(ItemStackUtil.createItem(var5, var3.getName()));
            }
            var2.setItem(4, ItemStackUtil.createItem(var3.getIcon().getType(), var3.getName()));
        }
        String var12 = this.plugin.translateMessageLines(var1, "yes-or-true", false, null)[0];
        String var6 = this.plugin.translateMessageLines(var1, "no-or-false", false, null)[0];
        if (PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT_COMBO)) {
            Material var7 =
                    Material.getMaterial(
                            this.plugin.getConfiguration().getString("custom-kit.combo-item"));
            if (var7 != null) {
                var2.setItem(
                        5,
                        ItemStackUtil.createItem(
                                var7,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("custom-kit.combo")
                                                .replace(
                                                        "<value>",
                                                        var3.isCombo() ? var12 : var6))));
            }
        }
        if (PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT_HORSE)) {
            Material var13 =
                    Material.getMaterial(
                            this.plugin.getConfiguration().getString("custom-kit.horse-item"));
            if (var13 != null) {
                var2.setItem(
                        6,
                        ItemStackUtil.createItem(
                                var13,
                                CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("custom-kit.horse"))
                                        .replace("<value>", var3.isHorse() ? var12 : var6)));
            }
        }
        if (PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT_BUILD)) {
            Material var14 =
                    Material.getMaterial(
                            this.plugin.getConfiguration().getString("custom-kit.build-item"));
            if (var14 != null) {
                var2.setItem(
                        7,
                        ItemStackUtil.createItem(
                                var14,
                                CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("custom-kit.build"))
                                        .replace("<value>", var3.isBuild() ? var12 : var6)));
            }
        }
        if (PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT_BOW)) {
            var2.setItem(
                    8,
                    ItemStackUtil.createItem(
                            Material.BOW,
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.bow"))
                                    .replace("<value>", var3.isOnlyBow() ? var12 : var6)));
        }
        for (int var15 = 18; var15 < 54; var15++) {
            ItemStack var8 = var3.getInv()[var15 - 18];
            if (ItemStackUtil.isValid(var8)) {
                var2.setItem(var15, var8);
            } else {
                var2.setItem(
                        var15,
                        ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, var4, (byte) 1));
            }
        }
        String var16 = this.plugin.getConfiguration().getString("custom-kit.second-line");
        String[] var17 = var16.split(":");
        Material var9 = Material.getMaterial(var17[0]);
        if (var9 == null) {
            var9 = Material.STAINED_GLASS_PANE;
        }
        byte var10 = (byte) (var17.length > 1 ? Integer.parseInt(var17[1]) : 0);
        for (int var11 = 9; var11 < 18; var11++) {
            var2.setItem(var11, ItemStackUtil.createItem(var9, " ", var10));
        }
        var1.openInventory(var2);
        return true;
    }

    public void openKitEditor(Player var1) {
        Inventory var2 =
                Bukkit.createInventory(
                        null,
                        this.plugin.practiceUtils.getEditorInventorySize(0),
                        CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("kit-editor-title")));
        for (BattleKit var4 : this.plugin.kits) {
            if (var4.isEditable() && var4.getMergedEditor() == null && var4.getIcon() != null) {
                var2.addItem(new ItemStack[] {var4.getIcon()});
            }
        }
        var1.openInventory(var2);
    }

    public void refreshCustomKitMeta(Player var1) {
        this.setCustomKitMeta(var1, this.getPlayerKits(var1).getCustomKit());
    }

    public BattleKit getDefaultKit() {
        DefaultBattleKit var1 =
                new DefaultBattleKit(
                        CommonUtil.translateColors(
                                this.plugin
                                        .getConfiguration()
                                        .getString("custom-kit.default-name")));
        Material var2 =
                Material.getMaterial(
                        this.plugin.getConfiguration().getString("custom-kit.icon-material"));
        if (var2 != null) {
            var1.setIcon(ItemStackUtil.createItem(var2, var1.getName()));
        } else {
            var1.setIcon(ItemStackUtil.createItem(Material.DIAMOND_SWORD, var1.getName()));
        }
        if (this.plugin.getConfiguration().getString("custom-kit.premade") != null) {
            String var3 = this.plugin.getConfiguration().getString("custom-kit.premade");
            for (BattleKit var5 : this.plugin.kits) {
                if (var5.getName().equals(var3)) {
                    var1.setInventory(new ArrayList<>(var5.getInventory()));
                    var1.setHelmet(var5.getHelmet() == null ? null : var5.getHelmet().clone());
                    var1.setChestplate(
                            var5.getChestplate() == null ? null : var5.getChestplate().clone());
                    var1.setLeggings(
                            var5.getLeggings() == null ? null : var5.getLeggings().clone());
                    var1.setBoots(var5.getBoots() == null ? null : var5.getBoots().clone());
                    var1.getKitTypes().clear();
                    return var1;
                }
            }
        }
        var1.setHelmet(new ItemStack(Material.LEATHER_HELMET));
        var1.setChestplate(new ItemStack(Material.LEATHER_CHESTPLATE));
        var1.setLeggings(new ItemStack(Material.LEATHER_LEGGINGS));
        var1.setBoots(new ItemStack(Material.LEATHER_BOOTS));
        return var1;
    }

    public PlayerKits getPlayerKits(Player var1) {
        return this.getPlayerKits(var1, true);
    }

    public PlayerKits getPlayerKits(Player var1, boolean var2) {
        if (var1.hasMetadata(PLAYERKITS_META)) {
            MetadataValue var3 = this.plugin.getMetadata(var1, PLAYERKITS_META);
            if (var3 != null && var3.value() != null && var3.value() instanceof PlayerKits) {
                return (PlayerKits) var3.value();
            }
        }
        return var2 ? this.loadFromFile(var1.getUniqueId()) : null;
    }

    public PlayerKits loadFromFile(UUID var1) {
        PlayerDataFile var2 = new PlayerDataFile(this.plugin, var1);
        return this.loadPlayerKits(var1, var2);
    }

    public PlayerKits loadPlayerKits(UUID var1, PlayerDataFile var2) {
        YamlConfiguration var3 = var2.getConfig();
        if (var3 == null) {
            return null;
        }
        PlayerKits var4 = new PlayerKits(var1);
        Object var5 = var3.get("custom-kit");
        if (var5 instanceof BattleKit) {
            var4.setCustomKit((BattleKit) var5);
        }
        if (var4.getCustomKit() == null) {
            var4.setCustomKit(this.getDefaultKit());
        }
        if (var3.get("kits") != null) {
            for (Object var7 : var3.getList("kits")) {
                if (var7 instanceof BattleKit) {
                    var4.getEditedKits().add((BattleKit) var7);
                }
            }
        }
        return var4;
    }

    public void setCustomKitMeta(Player var1, BattleKit var2) {
        PlayerKits var3 = this.getPlayerKits(var1);
        var3.setCustomKit(var2);
        this.setPlayerKits(var1, var3);
    }

    public void setPlayerKits(Player var1, PlayerKits var2) {
        var1.setMetadata(PLAYERKITS_META, new FixedMetadataValue(this.plugin, var2));
    }
}
