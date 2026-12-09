package ga.strikepractice.preview;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.menu.impl.kitpreview.KitPreviewMenu;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.FormatUtils;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class KitPreview implements CommandExecutor, TabCompleter {

    private final StrikePractice plugin;

    private static final long EXPIRE_TICKS = TimeUnit.MINUTES.toSeconds(5L) * 20L;

    public static final Map<UUID, BattleKit> tempKits = new ConcurrentHashMap<>();

    public KitPreview(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length > 0) {
                try {
                    UUID var6 = UUID.fromString(var4[0]);
                    if (tempKits.containsKey(var6)) {
                        openPreview(var5, tempKits.get(var6), this.plugin);
                        return true;
                    }
                    this.plugin.sendMessage(var5, "invalid-kit");
                } catch (IllegalArgumentException var10) {
                }
                BattleKit var11 = BattleKit.getKit(var4[0]);
                if (var11 != null) {
                    openPreview(var5, var11, this.plugin);
                    return true;
                }
            }
            Inventory var12 =
                    Bukkit.createInventory(
                            null,
                            this.plugin.practiceUtils.getEditorInventorySize(1),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("preview.select-kit-title")));
            BattleKit var7 = this.plugin.getPlayerKitsHandler().getPlayerKits(var5).getCustomKit();
            if (var7 != null && var7.getIcon() != null) {
                var12.addItem(new ItemStack[] {var7.getIcon()});
            }
            for (BattleKit var9 : this.plugin.kits) {
                if (var9.getMergedEditor() == null
                        && var9.getIcon() != null
                        && !var9.getKitTypes().contains(BattleKitType.NONE)) {
                    var12.addItem(new ItemStack[] {var9.getIcon()});
                }
            }
            var5.openInventory(var12);
        }
        return true;
    }

    public static UUID registerTempKit(BattleKit var0) {
        UUID var1 = UUID.randomUUID();
        tempKits.put(var1, var0);
        Scheduler.runLater(() -> tempKits.remove(var1), EXPIRE_TICKS);
        return var1;
    }

    public static ItemStack createBackButton(Player var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        var0.setMetadata(
                "StrikePracticeBackButtonInventory",
                new FixedMetadataValue(var1, var0.getOpenInventory().getTopInventory()));
        ItemStack var2 = new ItemStack(Material.WOOL);
        ItemMeta var3 = var2.getItemMeta();
        var3.setDisplayName(
                CommonUtil.translateColors(var1.getConfiguration().getString("back-button-name")));
        var2.setItemMeta(var3);
        var2.setDurability((short) 14);
        return var2;
    }

    public static void openPreview(Player var0, BattleKit var1, StrikePractice var2) {
        if (var2.getConfiguration().getBoolean("modern-kit-guis")) {
            new KitPreviewMenu(var1, var0).openAsync();
        } else {
            ItemStack var3 = createBackButton(var0);
            var0.closeInventory();
            Inventory var4 =
                    Bukkit.createInventory(
                            null,
                            54,
                            CommonUtil.translateColors(
                                    var2.getConfiguration().getString("preview.title")));
            var0.openInventory(var4);
            var4.setItem(8, var3);
            BattleKit var5 = var1;
            if (var1.isStrikePracticeKit()) {
                if (StrikePractice.getInstance()
                        .getConfiguration()
                        .getStringList("custom-kit.replaces-kits")
                        .contains(var1.getName())) {
                    var5 =
                            StrikePractice.getInstance()
                                    .getPlayerKitsHandler()
                                    .getPlayerKits(var0)
                                    .getCustomKit();
                    var1 = var5;
                } else if (var1.isEditable() || var1.getMergedEditor() != null) {
                    if (var1.getMergedEditor() != null) {
                        BattleKit var6 = BattleKit.getKit(var1.getMergedEditor());
                        if (var6 != null) {
                            var5 =
                                    StrikePractice.getInstance()
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var0)
                                            .getEditedKit(var6, false);
                        } else {
                            var5 =
                                    StrikePractice.getInstance()
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var0)
                                            .getEditedKit(var1, false);
                        }
                    } else {
                        var5 =
                                StrikePractice.getInstance()
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var0)
                                        .getEditedKit(var1, false);
                    }
                }
            }
            if (var5.getHelmet() != null) {
                var4.setItem(0, var1.getHelmet());
            }
            if (var5.getChestplate() != null) {
                var4.setItem(1, var1.getChestplate());
            }
            if (var5.getLeggings() != null) {
                var4.setItem(2, var1.getLeggings());
            }
            if (var5.getBoots() != null) {
                var4.setItem(3, var1.getBoots());
            }
            String var14 = var2.translateMessageLines(var0, "yes-or-true", false, null)[0];
            String var7 = var2.translateMessageLines(var0, "no-or-false", false, null)[0];
            if (var1.isCombo()) {
                Material var8 =
                        Material.getMaterial(
                                var2.getConfiguration().getString("custom-kit.combo-item"));
                if (var8 != null) {
                    var4.addItem(
                            new ItemStack[] {
                                ItemStackUtil.createItem(
                                        var8,
                                        CommonUtil.translateColors(
                                                        var2.getConfiguration()
                                                                .getString("custom-kit.combo"))
                                                .replace("<value>", var1.isCombo() ? var14 : var7))
                            });
                }
            }
            if (var1.isHorse()) {
                Material var15 =
                        Material.getMaterial(
                                var2.getConfiguration().getString("custom-kit.horse-item"));
                if (var15 != null) {
                    var4.addItem(
                            new ItemStack[] {
                                ItemStackUtil.createItem(
                                        var15,
                                        CommonUtil.translateColors(
                                                        var2.getConfiguration()
                                                                .getString("custom-kit.horse"))
                                                .replace("<value>", var1.isHorse() ? var14 : var7))
                            });
                }
            }
            if (var1.isBuild()) {
                Material var16 =
                        Material.getMaterial(
                                var2.getConfiguration().getString("custom-kit.build-item"));
                if (var16 != null) {
                    var4.addItem(
                            new ItemStack[] {
                                ItemStackUtil.createItem(
                                        var16,
                                        CommonUtil.translateColors(
                                                        var2.getConfiguration()
                                                                .getString("custom-kit.build"))
                                                .replace("<value>", var1.isBuild() ? var14 : var7))
                            });
                }
            }
            if (var1.isOnlyBow()) {
                Material var17 =
                        Material.getMaterial(
                                var2.getConfiguration().getString("custom-kit.bow-item"));
                if (var17 != null) {
                    var4.addItem(
                            new ItemStack[] {
                                ItemStackUtil.createItem(
                                        var17,
                                        CommonUtil.translateColors(
                                                        var2.getConfiguration()
                                                                .getString("custom-kit.bow"))
                                                .replace(
                                                        "<value>", var1.isOnlyBow() ? var14 : var7))
                            });
                }
            }
            if (var1.isElo()) {
                Material var18 =
                        Material.getMaterial(var2.getConfiguration().getString("preview.elo-item"));
                if (var18 != null) {
                    var4.addItem(
                            new ItemStack[] {
                                ItemStackUtil.createItem(
                                        var18,
                                        CommonUtil.translateColors(
                                                        var2.getConfiguration()
                                                                .getString("preview.elo-name"))
                                                .replace("<value>", var1.isElo() ? var14 : var7))
                            });
                }
            }
            if (!var1.getPotions().isEmpty()) {
                ItemStack var19 = new ItemStack(Material.POTION);
                ItemMeta var9 = var19.getItemMeta();
                var9.setDisplayName(
                        CommonUtil.translateColors(
                                var2.getConfiguration().getString("preview.pots")));
                ArrayList var10 = new ArrayList();
                String var11 =
                        CommonUtil.translateColors(
                                var2.getConfiguration().getString("preview.potions"));
                for (PotionEffect var13 : var1.getPotions()) {
                    var10.add(FormatUtils.formatPotionEffect(var11, var13));
                }
                var9.setLore(var10);
                var19.setItemMeta(var9);
                var4.addItem(new ItemStack[] {var19});
            }
            for (int var20 = 18; var20 < 54; var20++) {
                var4.setItem(var20, var5.getInventory().get(var20 - 18));
            }
        }
    }

    public List<String> onTabComplete(
            CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length == 1) {
            List<String> var5 =
                    this.plugin.kits.stream().map(BattleKit::getName).collect(Collectors.toList());
            var5.removeIf(var1x -> !var1x.toLowerCase().contains(var4[0].toLowerCase()));
            var5.sort(new ContainsComparator(var4[0]));
            return var5;
        } else {
            return null;
        }
    }
}
