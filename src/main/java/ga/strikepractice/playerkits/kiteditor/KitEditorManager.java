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

    public static void startEditing(Player var0, BattleKit var1) {
        if (var1.isEditable()
                && !StrikePractice.getAPI().isInQueue(var0)
                && !StrikePractice.getAPI().isSpectator(var0)
                && !StrikePractice.getAPI().isInEvent(var0)) {
            if (StrikePractice.getInstance().getConfiguration().get("editing-place") == null) {
                var0.sendMessage(
                        ChatColor.RED + "Editing place hasn't been set! Use /sprac setediting");
            } else {
                SerializableLocation var2 =
                        SerializableLocation.fromString(
                                StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getString("editing-place"));
                Teleporter.teleportDirect(var0, var2.toLocation());
                StrikePractice.getInstance().clear(var0, false, false);
                BattleKit var3 =
                        StrikePractice.getInstance()
                                .getPlayerKitsHandler()
                                .getPlayerKits(var0)
                                .getEditedKit(var1.getName());
                if (var3 == null) {
                    var3 = new DefaultBattleKit(var1.getName());
                    var3.setInventory(new ArrayList<>(var1.getInventory()));
                    for (ItemStack var5 : var3.getInventory()) {
                        if (var5 != null && var5.getAmount() < 1) {
                            var5.setAmount(1);
                        }
                    }
                    var3.setHelmet(var1.getHelmet() == null ? null : var1.getHelmet().clone());
                    if (var3.getHelmet() != null && var3.getHelmet().getAmount() < 1) {
                        var3.getHelmet().setAmount(1);
                    }
                    var3.setChestplate(
                            var1.getChestplate() == null ? null : var1.getChestplate().clone());
                    if (var3.getChestplate() != null && var3.getChestplate().getAmount() < 1) {
                        var3.getChestplate().setAmount(1);
                    }
                    var3.setLeggings(
                            var1.getLeggings() == null ? null : var1.getLeggings().clone());
                    if (var3.getLeggings() != null && var3.getLeggings().getAmount() < 1) {
                        var3.getLeggings().setAmount(1);
                    }
                    var3.setBoots(var1.getBoots() == null ? null : var1.getBoots().clone());
                    if (var3.getBoots() != null && var3.getBoots().getAmount() < 1) {
                        var3.getBoots().setAmount(1);
                    }
                    var3.getKitTypes().clear();
                }
                var3.setChestAccess(var1.isChestAccess());
                editingKits.put(var0.getUniqueId(), var1);
                applyKitToInventory(var0, var3);
            }
        }
    }

    public static void applyKitToInventory(Player var0, BattleKit var1) {
        if (!PlayerInventory.isInventoryModDisabled()) {
            PlayerInventory.setContents(var0, var1.getInv());
            if (StrikePractice.getInstance()
                    .getConfiguration()
                    .getBoolean("kit-editor.allow-editing-armor")) {
                var0.getInventory().setHelmet(var1.getHelmet());
                var0.getInventory().setChestplate(var1.getChestplate());
                var0.getInventory().setLeggings(var1.getLeggings());
                var0.getInventory().setBoots(var1.getBoots());
            }
            var0.updateInventory();
        }
    }

    public static BattleKit getKitEditing(Player var0) {
        return editingKits.containsKey(var0.getUniqueId())
                ? editingKits.get(var0.getUniqueId())
                : null;
    }

    public static void resetKit(Player var0) {
        if (isEditing(var0)) {
            BattleKit var1 = null;
            BattleKit var2 = getKitEditing(var0);
            if (var2 != null) {
                for (BattleKit var4 : StrikePractice.getInstance().kits) {
                    if (var2.getName().equals(var4.getName())) {
                        var1 = var4;
                    }
                }
            }
            if (var1 != null) {
                DefaultBattleKit var8 = new DefaultBattleKit(var1.getName());
                var8.setInventory(new ArrayList<>(var1.getInventory()));
                for (ItemStack var5 : var8.getInventory()) {
                    if (var5 != null && var5.getAmount() < 1) {
                        var5.setAmount(1);
                    }
                }
                var8.setHelmet(var1.getHelmet() == null ? null : var1.getHelmet().clone());
                if (var8.getHelmet() != null && var8.getHelmet().getAmount() < 1) {
                    var8.getHelmet().setAmount(1);
                }
                var8.setChestplate(
                        var1.getChestplate() == null ? null : var1.getChestplate().clone());
                if (var8.getChestplate() != null && var8.getChestplate().getAmount() < 1) {
                    var8.getChestplate().setAmount(1);
                }
                var8.setLeggings(var1.getLeggings() == null ? null : var1.getLeggings().clone());
                if (var8.getLeggings() != null && var8.getLeggings().getAmount() < 1) {
                    var8.getLeggings().setAmount(1);
                }
                var8.setBoots(var1.getBoots() == null ? null : var1.getBoots().clone());
                if (var8.getBoots() != null && var8.getBoots().getAmount() < 1) {
                    var8.getBoots().setAmount(1);
                }
                var8.setChestAccess(var1.isChestAccess());
                var8.getKitTypes().clear();
                StrikePractice.getInstance().clear(var0, false, true);
                applyKitToInventory(var0, var8);
                PlayerKits var10 =
                        StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(var0);
                BattleKit var11 = null;
                for (BattleKit var7 : var10.getEditedKits()) {
                    if (var8.getName().equals(var7.getName())) {
                        var11 = var7;
                    }
                }
                if (var11 != null) {
                    var10.getEditedKits().remove(var11);
                }
                var10.getEditedKits().add(var8);
                StrikePractice.getInstance().sendMessage(var0, "kit-reset");
                saveAsync(var0);
            }
        }
    }

    public static boolean isEditing(Player var0) {
        return editingKits.containsKey(var0.getUniqueId());
    }

    public static void saveEditedKit(Player var0, BattleKit var1, String var2, ItemStack var3) {
        DefaultBattleKit var4 = new DefaultBattleKit(var2);
        var4.setIcon(var3);
        if (StrikePractice.getInstance()
                .getConfiguration()
                .getBoolean("kit-editor.allow-editing-armor")) {
            var4.setHelmet(
                    var0.getInventory().getHelmet() == null
                            ? null
                            : var0.getInventory().getHelmet().clone());
            var4.setChestplate(
                    var0.getInventory().getChestplate() == null
                            ? null
                            : var0.getInventory().getChestplate().clone());
            var4.setLeggings(
                    var0.getInventory().getLeggings() == null
                            ? null
                            : var0.getInventory().getLeggings().clone());
            var4.setBoots(
                    var0.getInventory().getBoots() == null
                            ? null
                            : var0.getInventory().getBoots().clone());
        } else {
            var4.setHelmet(var1.getHelmet() == null ? null : var1.getHelmet().clone());
            var4.setChestplate(var1.getChestplate() == null ? null : var1.getChestplate().clone());
            var4.setLeggings(var1.getLeggings() == null ? null : var1.getLeggings().clone());
            var4.setBoots(var1.getBoots() == null ? null : var1.getBoots().clone());
        }
        var4.getInventory().clear();
        var4.setInventory(new ArrayList<>(Arrays.asList(ItemStackUtil.getContents(var0))));
        for (ItemStack var6 : var4.getInventory()) {
            if (var6 != null && var6.getAmount() < 1) {
                var6.setAmount(1);
            }
        }
        if (var4.getHelmet() != null && var4.getHelmet().getAmount() < 1) {
            var4.getHelmet().setAmount(1);
        }
        if (var4.getChestplate() != null && var4.getChestplate().getAmount() < 1) {
            var4.getChestplate().setAmount(1);
        }
        if (var4.getLeggings() != null && var4.getLeggings().getAmount() < 1) {
            var4.getLeggings().setAmount(1);
        }
        if (var4.getBoots() != null && var4.getBoots().getAmount() < 1) {
            var4.getBoots().setAmount(1);
        }
        PlayerKits var9 = StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(var0);
        BattleKit var10 = null;
        for (BattleKit var8 : var9.getEditedKits()) {
            if (var4.getName().equals(var8.getName())) {
                var10 = var8;
            }
        }
        if (var10 != null) {
            var9.getEditedKits().remove(var10);
        }
        if (!CheckKitItemsHelper.isValidEditedKit(var4, var1)
                && !StrikePractice.getInstance()
                        .getConfiguration()
                        .getBoolean("no-kit-editor-check")) {
            String var11 =
                    var0.getName()
                            + "'s player kit items differ from the original kit! This might mean the player has abused items from other kits. If this message is a bug add 'no-kit-editor-check: true' in the config.yml and report this problem.";
            Bukkit.getLogger().info(var11);
            var0.sendMessage(ChatColor.RED + "Invalid items in kit!");
            if (PermissionsManager.hasPermission(var0, Permission.ADMIN)) {
                var0.sendMessage(ChatColor.GRAY + "[Admin] See console if this is a bug.");
            }
        } else {
            var9.getEditedKits().add(var4);
            StrikePractice.getInstance().sendMessage(var0, "kit-saved");
            saveAsync(var0);
        }
    }

    public static void leaveEditor(Player var0) {
        editingKits.remove(var0.getUniqueId());
        StrikePractice.getInstance().clear(var0, true, true);
    }

    private static void saveAsync(Player var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        Scheduler.runAsync(
                () -> {
                    if (var0 != null) {
                        PlayerKits var2 = var1.getPlayerKitsHandler().getPlayerKits(var0);
                        var2.savePlayerKitsToFile();
                    }
                });
    }
}
