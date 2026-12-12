package ga.strikepractice.playerkits.kiteditor;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.DefaultBattleKit;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.playerkits.CheckKitItemsHelper;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class KitEditorManager {
    private static final Map<UUID, BattleKit> editingKits = new HashMap<>();

    public static void startEditing(Player player, BattleKit kit) {
        if (!(kit.isEditable() && !StrikePractice.getAPI().isInQueue(player)
                && !StrikePractice.getAPI().isSpectator(player) && !StrikePractice.getAPI().isInEvent(player))) {
            return;
        }

        if (StrikePractice.getInstance().getConfiguration().get("editing-place") == null) {
            player.sendMessage(ChatColor.RED + "Editing place hasn't been set! Use /sprac setediting");
        } else {
            SerializableLocation serializableLocation = SerializableLocation.fromString(StrikePractice.getInstance()
                    .getConfiguration().getString("editing-place"));
            Teleporter.teleportDirect(player, serializableLocation.toLocation());
            StrikePractice.getInstance().clear(player, false, false);
            BattleKit selectedKit = StrikePractice.getInstance().getPlayerKitsHandler()
                    .getPlayerKits(player).getEditedKit(kit.getName());
            if (selectedKit == null) {
                selectedKit = new DefaultBattleKit(kit.getName());
                selectedKit.setInventory(new ArrayList<>(kit.getInventory()));
                for (ItemStack item : selectedKit.getInventory()) {
                    if (item != null && item.getAmount() < 1) {
                        item.setAmount(1);
                    }
                }
                selectedKit.setHelmet(kit.getHelmet() == null ? null : kit.getHelmet().clone());
                if (selectedKit.getHelmet() != null && selectedKit.getHelmet().getAmount() < 1) {
                    selectedKit.getHelmet().setAmount(1);
                }
                selectedKit.setChestplate(kit.getChestplate() == null ? null : kit.getChestplate().clone());
                if (selectedKit.getChestplate() != null && selectedKit.getChestplate().getAmount() < 1) {
                    selectedKit.getChestplate().setAmount(1);
                }
                selectedKit.setLeggings(kit.getLeggings() == null ? null : kit.getLeggings().clone());
                if (selectedKit.getLeggings() != null && selectedKit.getLeggings().getAmount() < 1) {
                    selectedKit.getLeggings().setAmount(1);
                }
                selectedKit.setBoots(kit.getBoots() == null ? null : kit.getBoots().clone());
                if (selectedKit.getBoots() != null && selectedKit.getBoots().getAmount() < 1) {
                    selectedKit.getBoots().setAmount(1);
                }
                selectedKit.getKitTypes().clear();
            }
            selectedKit.setChestAccess(kit.isChestAccess());
            editingKits.put(player.getUniqueId(), kit);
            applyKitToInventory(player, selectedKit);
        }
    }

    public static void applyKitToInventory(Player player, BattleKit kit) {
        if (PlayerInventory.isInventoryModDisabled()) {
            return;
        }

        PlayerInventory.setContents(player, kit.getInv());
        if (StrikePractice.getInstance().getConfiguration().getBoolean("kit-editor.allow-editing-armor")) {
            player.getInventory().setHelmet(kit.getHelmet());
            player.getInventory().setChestplate(kit.getChestplate());
            player.getInventory().setLeggings(kit.getLeggings());
            player.getInventory().setBoots(kit.getBoots());
        }
        player.updateInventory();
    }

    public static BattleKit getKitEditing(Player player) {
        return editingKits.containsKey(player.getUniqueId()) ? editingKits.get(player.getUniqueId()) : null;
    }

    public static void resetKit(Player player) {
        if (!isEditing(player)) {
            return;
        }

        BattleKit kit = null;
        BattleKit kitEditing = getKitEditing(player);
        if (kitEditing != null) {
            for (BattleKit currentKit : StrikePractice.getInstance().kits) {
                if (kitEditing.getName().equals(currentKit.getName())) {
                    kit = currentKit;
                }
            }
        }
        if (kit == null) {
            return;
        }

        DefaultBattleKit defaultBattleKit = new DefaultBattleKit(kit.getName());
        defaultBattleKit.setInventory(new ArrayList<>(kit.getInventory()));
        for (ItemStack item : defaultBattleKit.getInventory()) {
            if (item != null && item.getAmount() < 1) {
                item.setAmount(1);
            }
        }
        defaultBattleKit.setHelmet(kit.getHelmet() == null ? null : kit.getHelmet().clone());
        if (defaultBattleKit.getHelmet() != null && defaultBattleKit.getHelmet().getAmount() < 1) {
            defaultBattleKit.getHelmet().setAmount(1);
        }
        defaultBattleKit.setChestplate(kit.getChestplate() == null ? null : kit.getChestplate().clone());
        if (defaultBattleKit.getChestplate() != null && defaultBattleKit.getChestplate().getAmount() < 1) {
            defaultBattleKit.getChestplate().setAmount(1);
        }
        defaultBattleKit.setLeggings(kit.getLeggings() == null ? null : kit.getLeggings().clone());
        if (defaultBattleKit.getLeggings() != null && defaultBattleKit.getLeggings().getAmount() < 1) {
            defaultBattleKit.getLeggings().setAmount(1);
        }
        defaultBattleKit.setBoots(kit.getBoots() == null ? null : kit.getBoots().clone());
        if (defaultBattleKit.getBoots() != null && defaultBattleKit.getBoots().getAmount() < 1) {
            defaultBattleKit.getBoots().setAmount(1);
        }
        defaultBattleKit.setChestAccess(kit.isChestAccess());
        defaultBattleKit.getKitTypes().clear();
        StrikePractice.getInstance().clear(player, false, true);
        applyKitToInventory(player, defaultBattleKit);
        PlayerKits playerKits = StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(player);
        BattleKit selectedKit = null;
        for (BattleKit currentKit : playerKits.getEditedKits()) {
            if (defaultBattleKit.getName().equals(currentKit.getName())) {
                selectedKit = currentKit;
            }
        }
        if (selectedKit != null) {
            playerKits.getEditedKits().remove(selectedKit);
        }
        playerKits.getEditedKits().add(defaultBattleKit);
        StrikePractice.getInstance().sendMessage(player, "kit-reset");
        saveAsync(player);
    }

    public static boolean isEditing(Player player) {
        return editingKits.containsKey(player.getUniqueId());
    }

    public static void saveEditedKit(Player player, BattleKit kit, String name, ItemStack item) {
        DefaultBattleKit defaultBattleKit = new DefaultBattleKit(name);
        defaultBattleKit.setIcon(item);
        if (StrikePractice.getInstance().getConfiguration().getBoolean("kit-editor.allow-editing-armor")) {
            defaultBattleKit.setHelmet(player.getInventory().getHelmet() == null
                    ? null : player.getInventory().getHelmet().clone());
            defaultBattleKit.setChestplate(player.getInventory().getChestplate() == null
                    ? null : player.getInventory().getChestplate().clone());
            defaultBattleKit.setLeggings(player.getInventory().getLeggings() == null
                    ? null : player.getInventory().getLeggings().clone());
            defaultBattleKit.setBoots(player.getInventory().getBoots() == null
                    ? null : player.getInventory().getBoots().clone());
        } else {
            defaultBattleKit.setHelmet(kit.getHelmet() == null ? null : kit.getHelmet().clone());
            defaultBattleKit.setChestplate(kit.getChestplate() == null ? null : kit.getChestplate().clone());
            defaultBattleKit.setLeggings(kit.getLeggings() == null ? null : kit.getLeggings().clone());
            defaultBattleKit.setBoots(kit.getBoots() == null ? null : kit.getBoots().clone());
        }
        defaultBattleKit.getInventory().clear();
        defaultBattleKit.setInventory(new ArrayList<>(Arrays.asList(ItemStackUtil.getContents(player))));
        for (ItemStack currentItem : defaultBattleKit.getInventory()) {
            if (currentItem != null && currentItem.getAmount() < 1) {
                currentItem.setAmount(1);
            }
        }
        if (defaultBattleKit.getHelmet() != null && defaultBattleKit.getHelmet().getAmount() < 1) {
            defaultBattleKit.getHelmet().setAmount(1);
        }
        if (defaultBattleKit.getChestplate() != null && defaultBattleKit.getChestplate().getAmount() < 1) {
            defaultBattleKit.getChestplate().setAmount(1);
        }
        if (defaultBattleKit.getLeggings() != null && defaultBattleKit.getLeggings().getAmount() < 1) {
            defaultBattleKit.getLeggings().setAmount(1);
        }
        if (defaultBattleKit.getBoots() != null && defaultBattleKit.getBoots().getAmount() < 1) {
            defaultBattleKit.getBoots().setAmount(1);
        }
        PlayerKits playerKits = StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(player);
        BattleKit selectedKit = null;
        for (BattleKit currentKit : playerKits.getEditedKits()) {
            if (defaultBattleKit.getName().equals(currentKit.getName())) {
                selectedKit = currentKit;
            }
        }
        if (selectedKit != null) {
            playerKits.getEditedKits().remove(selectedKit);
        }
        if (!CheckKitItemsHelper.isValidEditedKit(defaultBattleKit, kit) && !StrikePractice.getInstance()
                .getConfiguration().getBoolean("no-kit-editor-check")) {
            String displayName = player.getName()
                    + "'s player kit items differ from the original kit! This might mean the player has abused items from other kits. If this message is a bug add 'no-kit-editor-check: true' in the config.yml and report this problem.";
            Bukkit.getLogger().info(displayName);
            player.sendMessage(ChatColor.RED + "Invalid items in kit!");
            if (PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                player.sendMessage(ChatColor.GRAY + "[Admin] See console if this is a bug.");
            }
        } else {
            playerKits.getEditedKits().add(defaultBattleKit);
            StrikePractice.getInstance().sendMessage(player, "kit-saved");
            saveAsync(player);
        }
    }

    public static void leaveEditor(Player player) {
        editingKits.remove(player.getUniqueId());
        StrikePractice.getInstance().clear(player, true, true);
    }

    private static void saveAsync(Player player) {
        StrikePractice plugin = StrikePractice.getInstance();
        Scheduler.runAsync(() -> {
            if (player != null) {
                PlayerKits playerKits = plugin.getPlayerKitsHandler().getPlayerKits(player);
                playerKits.savePlayerKitsToFile();
            }
        });
    }
}
