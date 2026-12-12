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

    public PlayerKitsManager(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean openCustomKit(Player player) {
        if (player.hasMetadata("StrikePracticeLoadingPlayerData")) {
            this.plugin.sendMessage(player, "data-not-loaded");
            return false;
        }
        Inventory inventory = Bukkit.createInventory(null, 54,
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("custom-kit.main-title")));
        this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(player);
        BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
        String customKitAir =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("custom-kit.air"));
        if (PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT_ARMOR)) {
            if (ItemStackUtil.isValid(customKit.getHelmet())) {
                inventory.setItem(0, customKit.getHelmet());
            } else {
                inventory.setItem(0, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, customKitAir, (byte) 1));
            }
            if (ItemStackUtil.isValid(customKit.getChestplate())) {
                inventory.setItem(1, customKit.getChestplate());
            } else {
                inventory.setItem(1, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, customKitAir, (byte) 1));
            }
            if (ItemStackUtil.isValid(customKit.getLeggings())) {
                inventory.setItem(2, customKit.getLeggings());
            } else {
                inventory.setItem(2, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, customKitAir, (byte) 1));
            }
            if (ItemStackUtil.isValid(customKit.getBoots())) {
                inventory.setItem(3, customKit.getBoots());
            } else {
                inventory.setItem(3, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, customKitAir, (byte) 1));
            }
        }
        inventory.setItem(4, customKit.getIcon());
        if (inventory.getItem(4) == null) {
            Material material =
                    Material.getMaterial(this.plugin.getConfiguration().getString("custom-kit.icon-material"));
            if (material != null) {
                customKit.setIcon(ItemStackUtil.createItem(material, customKit.getName()));
            }
            inventory.setItem(4, ItemStackUtil.createItem(customKit.getIcon().getType(), customKit.getName()));
        }
        String yesText = this.plugin.translateMessageLines(player, "yes-or-true", false, null)[0];
        String noText = this.plugin.translateMessageLines(player, "no-or-false", false, null)[0];
        if (PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT_COMBO)) {
            Material material =
                    Material.getMaterial(this.plugin.getConfiguration().getString("custom-kit.combo-item"));
            if (material != null) {
                inventory.setItem(5, ItemStackUtil.createItem(material,
                        CommonUtil.translateColors(this.plugin.getConfiguration().getString("custom-kit.combo")
                        .replace("<value>", customKit.isCombo() ? yesText : noText))));
            }
        }
        if (PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT_HORSE)) {
            Material material =
                    Material.getMaterial(this.plugin.getConfiguration().getString("custom-kit.horse-item"));
            if (material != null) {
                inventory.setItem(6, ItemStackUtil.createItem(material,
                        CommonUtil.translateColors(this.plugin.getConfiguration().getString("custom-kit.horse"))
                        .replace("<value>", customKit.isHorse() ? yesText : noText)));
            }
        }
        if (PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT_BUILD)) {
            Material material =
                    Material.getMaterial(this.plugin.getConfiguration().getString("custom-kit.build-item"));
            if (material != null) {
                inventory.setItem(7, ItemStackUtil.createItem(material,
                        CommonUtil.translateColors(this.plugin.getConfiguration().getString("custom-kit.build"))
                        .replace("<value>", customKit.isBuild() ? yesText : noText)));
            }
        }
        if (PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT_BOW)) {
            inventory.setItem(8, ItemStackUtil.createItem(Material.BOW,
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("custom-kit.bow"))
                    .replace("<value>", customKit.isOnlyBow() ? yesText : noText)));
        }
        for (int index = 18; index < 54; index++) {
            ItemStack item = customKit.getInv()[index - 18];
            if (ItemStackUtil.isValid(item)) {
                inventory.setItem(index, item);
            } else {
                inventory.setItem(index,
                        ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, customKitAir, (byte) 1));
            }
        }
        String customKitSecondLine = this.plugin.getConfiguration().getString("custom-kit.second-line");
        String[] parts = customKitSecondLine.split(":");
        Material material = Material.getMaterial(parts[0]);
        if (material == null) {
            material = Material.STAINED_GLASS_PANE;
        }
        byte data = (byte) (parts.length > 1 ? Integer.parseInt(parts[1]) : 0);
        for (int i = 9; i < 18; i++) {
            inventory.setItem(i, ItemStackUtil.createItem(material, " ", data));
        }
        player.openInventory(inventory);
        return true;
    }

    public void openKitEditor(Player player) {
        Inventory inventory = Bukkit.createInventory(null, this.plugin.practiceUtils.getEditorInventorySize(0),
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("kit-editor-title")));
        for (BattleKit kit : this.plugin.kits) {
            if (kit.isEditable() && kit.getMergedEditor() == null && kit.getIcon() != null) {
                inventory.addItem(new ItemStack[] {kit.getIcon()});
            }
        }
        player.openInventory(inventory);
    }

    public void refreshCustomKitMeta(Player player) {
        this.setCustomKitMeta(player, this.getPlayerKits(player).getCustomKit());
    }

    public BattleKit getDefaultKit() {
        DefaultBattleKit defaultBattleKit = new DefaultBattleKit(CommonUtil.translateColors(this.plugin
                .getConfiguration().getString("custom-kit.default-name")));
        Material material =
                Material.getMaterial(this.plugin.getConfiguration().getString("custom-kit.icon-material"));
        if (material != null) {
            defaultBattleKit.setIcon(ItemStackUtil.createItem(material, defaultBattleKit.getName()));
        } else {
            defaultBattleKit.setIcon(ItemStackUtil.createItem(Material.DIAMOND_SWORD, defaultBattleKit.getName()));
        }
        if (this.plugin.getConfiguration().getString("custom-kit.premade") != null) {
            String customKitPremade = this.plugin.getConfiguration().getString("custom-kit.premade");
            for (BattleKit kit : this.plugin.kits) {
                if (kit.getName().equals(customKitPremade)) {
                    defaultBattleKit.setInventory(new ArrayList<>(kit.getInventory()));
                    defaultBattleKit.setHelmet(kit.getHelmet() == null ? null : kit.getHelmet().clone());
                    defaultBattleKit.setChestplate(
                            kit.getChestplate() == null ? null : kit.getChestplate().clone());
                    defaultBattleKit.setLeggings(kit.getLeggings() == null ? null : kit.getLeggings().clone());
                    defaultBattleKit.setBoots(kit.getBoots() == null ? null : kit.getBoots().clone());
                    defaultBattleKit.getKitTypes().clear();
                    return defaultBattleKit;
                }
            }
        }
        defaultBattleKit.setHelmet(new ItemStack(Material.LEATHER_HELMET));
        defaultBattleKit.setChestplate(new ItemStack(Material.LEATHER_CHESTPLATE));
        defaultBattleKit.setLeggings(new ItemStack(Material.LEATHER_LEGGINGS));
        defaultBattleKit.setBoots(new ItemStack(Material.LEATHER_BOOTS));
        return defaultBattleKit;
    }

    public PlayerKits getPlayerKits(Player player) {
        return this.getPlayerKits(player, true);
    }

    public PlayerKits getPlayerKits(Player player, boolean loadIfMissing) {
        if (player.hasMetadata(PLAYERKITS_META)) {
            MetadataValue metadataValue = this.plugin.getMetadata(player, PLAYERKITS_META);
            if (metadataValue != null && metadataValue.value() != null
                    && metadataValue.value() instanceof PlayerKits) {
                return (PlayerKits) metadataValue.value();
            }
        }
        return loadIfMissing ? this.loadFromFile(player.getUniqueId()) : null;
    }

    public PlayerKits loadFromFile(UUID playerId) {
        PlayerDataFile playerDataFile = new PlayerDataFile(this.plugin, playerId);
        return this.loadPlayerKits(playerId, playerDataFile);
    }

    public PlayerKits loadPlayerKits(UUID playerId, PlayerDataFile playerDataFile) {
        YamlConfiguration config = playerDataFile.getConfig();
        if (config == null) {
            return null;
        }
        PlayerKits playerKits = new PlayerKits(playerId);
        Object customKit = config.get("custom-kit");
        if (customKit instanceof BattleKit) {
            playerKits.setCustomKit((BattleKit) customKit);
        }
        if (playerKits.getCustomKit() == null) {
            playerKits.setCustomKit(this.getDefaultKit());
        }
        if (config.get("kits") != null) {
            for (Object configuredKit : config.getList("kits")) {
                if (configuredKit instanceof BattleKit) {
                    playerKits.getEditedKits().add((BattleKit) configuredKit);
                }
            }
        }
        return playerKits;
    }

    public void setCustomKitMeta(Player player, BattleKit kit) {
        PlayerKits playerKits = this.getPlayerKits(player);
        playerKits.setCustomKit(kit);
        this.setPlayerKits(player, playerKits);
    }

    public void setPlayerKits(Player player, PlayerKits playerKits) {
        player.setMetadata(PLAYERKITS_META, new FixedMetadataValue(this.plugin, playerKits));
    }
}
