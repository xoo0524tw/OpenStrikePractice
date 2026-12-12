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

    public KitPreview(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length > 0) {
                try {
                    UUID playerId = UUID.fromString(args[0]);
                    if (tempKits.containsKey(playerId)) {
                        openPreview(player, tempKits.get(playerId), this.plugin);
                        return true;
                    }
                    this.plugin.sendMessage(player, "invalid-kit");
                } catch (IllegalArgumentException ignored) {
                }
                BattleKit kit = BattleKit.getKit(args[0]);
                if (kit != null) {
                    openPreview(player, kit, this.plugin);
                    return true;
                }
            }
            Inventory inventory = Bukkit.createInventory(null,
                    this.plugin.practiceUtils.getEditorInventorySize(1), CommonUtil.translateColors(this.plugin
                    .getConfiguration().getString("preview.select-kit-title")));
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
            if (customKit != null && customKit.getIcon() != null) {
                inventory.addItem(new ItemStack[] {customKit.getIcon()});
            }
            for (BattleKit kit : this.plugin.kits) {
                if (kit.getMergedEditor() == null && kit.getIcon() != null
                        && !kit.getKitTypes().contains(BattleKitType.NONE)) {
                    inventory.addItem(new ItemStack[] {kit.getIcon()});
                }
            }
            player.openInventory(inventory);
        }
        return true;
    }

    public static UUID registerTempKit(BattleKit kit) {
        UUID playerId = UUID.randomUUID();
        tempKits.put(playerId, kit);
        Scheduler.runLater(() -> tempKits.remove(playerId), EXPIRE_TICKS);
        return playerId;
    }

    public static ItemStack createBackButton(Player player) {
        StrikePractice plugin = StrikePractice.getInstance();
        player.setMetadata("StrikePracticeBackButtonInventory",
                new FixedMetadataValue(plugin, player.getOpenInventory().getTopInventory()));
        ItemStack item = new ItemStack(Material.WOOL);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(CommonUtil.translateColors(plugin.getConfiguration().getString("back-button-name")));
        item.setItemMeta(meta);
        item.setDurability((short) 14);
        return item;
    }

    public static void openPreview(Player player, BattleKit kit, StrikePractice plugin) {
        if (plugin.getConfiguration().getBoolean("modern-kit-guis")) {
            new KitPreviewMenu(kit, player).openAsync();
        } else {
            ItemStack backButton = createBackButton(player);
            player.closeInventory();
            Inventory inventory = Bukkit.createInventory(null, 54,
                    CommonUtil.translateColors(plugin.getConfiguration().getString("preview.title")));
            player.openInventory(inventory);
            inventory.setItem(8, backButton);
            BattleKit selectedKit = kit;
            if (kit.isStrikePracticeKit()) {
                if (StrikePractice.getInstance().getConfiguration().getStringList("custom-kit.replaces-kits")
                        .contains(kit.getName())) {
                    selectedKit = StrikePractice.getInstance().getPlayerKitsHandler()
                            .getPlayerKits(player).getCustomKit();
                    kit = selectedKit;
                } else if (kit.isEditable() || kit.getMergedEditor() != null) {
                    if (kit.getMergedEditor() != null) {
                        BattleKit otherKit = BattleKit.getKit(kit.getMergedEditor());
                        if (otherKit != null) {
                            selectedKit = StrikePractice.getInstance().getPlayerKitsHandler()
                                    .getPlayerKits(player).getEditedKit(otherKit, false);
                        } else {
                            selectedKit = StrikePractice.getInstance().getPlayerKitsHandler()
                                    .getPlayerKits(player).getEditedKit(kit, false);
                        }
                    } else {
                        selectedKit = StrikePractice.getInstance().getPlayerKitsHandler()
                                .getPlayerKits(player).getEditedKit(kit, false);
                    }
                }
            }
            if (selectedKit.getHelmet() != null) {
                inventory.setItem(0, kit.getHelmet());
            }
            if (selectedKit.getChestplate() != null) {
                inventory.setItem(1, kit.getChestplate());
            }
            if (selectedKit.getLeggings() != null) {
                inventory.setItem(2, kit.getLeggings());
            }
            if (selectedKit.getBoots() != null) {
                inventory.setItem(3, kit.getBoots());
            }
            String yesText = plugin.translateMessageLines(player, "yes-or-true", false, null)[0];
            String noText = plugin.translateMessageLines(player, "no-or-false", false, null)[0];
            if (kit.isCombo()) {
                Material material =
                        Material.getMaterial(plugin.getConfiguration().getString("custom-kit.combo-item"));
                if (material != null) {
                    inventory.addItem(new ItemStack[] {
                        ItemStackUtil.createItem(material, CommonUtil.translateColors(plugin.getConfiguration()
                                .getString("custom-kit.combo")).replace("<value>",
                                kit.isCombo() ? yesText : noText))
                    });
                }
            }
            if (kit.isHorse()) {
                Material material =
                        Material.getMaterial(plugin.getConfiguration().getString("custom-kit.horse-item"));
                if (material != null) {
                    inventory.addItem(new ItemStack[] {
                        ItemStackUtil.createItem(material, CommonUtil.translateColors(plugin.getConfiguration()
                                .getString("custom-kit.horse")).replace("<value>",
                                kit.isHorse() ? yesText : noText))
                    });
                }
            }
            if (kit.isBuild()) {
                Material material =
                        Material.getMaterial(plugin.getConfiguration().getString("custom-kit.build-item"));
                if (material != null) {
                    inventory.addItem(new ItemStack[] {
                        ItemStackUtil.createItem(material, CommonUtil.translateColors(plugin.getConfiguration()
                                .getString("custom-kit.build")).replace("<value>",
                                kit.isBuild() ? yesText : noText))
                    });
                }
            }
            if (kit.isOnlyBow()) {
                Material material =
                        Material.getMaterial(plugin.getConfiguration().getString("custom-kit.bow-item"));
                if (material != null) {
                    inventory.addItem(new ItemStack[] {
                        ItemStackUtil.createItem(material, CommonUtil.translateColors(plugin.getConfiguration()
                                .getString("custom-kit.bow")).replace("<value>",
                                kit.isOnlyBow() ? yesText : noText))
                    });
                }
            }
            if (kit.isElo()) {
                Material material = Material.getMaterial(plugin.getConfiguration().getString("preview.elo-item"));
                if (material != null) {
                    inventory.addItem(new ItemStack[] {
                        ItemStackUtil.createItem(material, CommonUtil.translateColors(plugin.getConfiguration()
                                .getString("preview.elo-name")).replace("<value>", kit.isElo() ? yesText : noText))
                    });
                }
            }
            if (!kit.getPotions().isEmpty()) {
                ItemStack item = new ItemStack(Material.POTION);
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(CommonUtil.translateColors(
                        plugin.getConfiguration().getString("preview.pots")));
                ArrayList<String> lore = new ArrayList<>();
                String previewPotions =
                        CommonUtil.translateColors(plugin.getConfiguration().getString("preview.potions"));
                for (PotionEffect potionEffect : kit.getPotions()) {
                    lore.add(FormatUtils.formatPotionEffect(previewPotions, potionEffect));
                }
                meta.setLore(lore);
                item.setItemMeta(meta);
                inventory.addItem(new ItemStack[] {item});
            }
            for (int index = 18; index < 54; index++) {
                inventory.setItem(index, selectedKit.getInventory().get(index - 18));
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return null;
        }

        List<String> lines = this.plugin.kits.stream().map(BattleKit::getName).collect(Collectors.toList());
        lines.removeIf(suggestion -> !suggestion.toLowerCase().contains(args[0].toLowerCase()));
        lines.sort(new ContainsComparator(args[0]));
        return lines;
    }
}
