package ga.strikepractice.playerkits.customkit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MaterialIdRemake;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SoundManager;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.function.BiConsumer;

public class CustomKitListener implements Listener {

    private final StrikePractice plugin;

    private boolean allowCustomKitEnchanting;

    public CustomKitListener(StrikePractice var1) {
        this.plugin = var1;
        try {
            Class.forName("org.bukkit.potion.Potion");
            this.allowCustomKitEnchanting = true;
        } catch (ClassNotFoundException var3) {
            if (SPDebugger.Companion.getTRACE()) {
                var3.printStackTrace();
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            ItemStack var2 = var1.getCurrentItem();
            Player var3 = (Player) var1.getWhoClicked();
            if (var1.getClickedInventory() != var3.getInventory()) {
                if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                    if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.custom-kit-name")))) {
                        var1.setCancelled(true);
                        if (var1.getSlot() > 8) {
                            ItemStack var4 = var1.getClickedInventory().getContents()[4];
                            ItemMeta var5 = var4.getItemMeta();
                            if (!var5.hasDisplayName()) {
                                var5.setDisplayName("");
                            }
                            if (var5.getDisplayName().length() < 32) {
                                var5.setDisplayName(
                                        CommonUtil.translateColors(
                                                var5.getDisplayName()
                                                        + var2.getItemMeta()
                                                                .getDisplayName()
                                                                .replace(
                                                                        ChatColor.BLUE
                                                                                + ""
                                                                                + ChatColor.BOLD,
                                                                        "")
                                                                .replace("SPACE", " ")));
                            }
                            if (var2.getItemMeta()
                                    .getDisplayName()
                                    .equals(ChatColor.RED + "DELETE NAME")) {
                                var5.setDisplayName("");
                            }
                            var4.setItemMeta(var5);
                            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var3);
                            BattleKit var6 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            if (var5.getDisplayName() != null
                                    && !var5.getDisplayName().equals("")) {
                                var6.setName(var5.getDisplayName());
                                var6.setIcon(
                                        ItemStackUtil.createItem(
                                                var6.getIcon().getType(), var6.getName()));
                            }
                            var3.sendMessage(
                                    CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString("custom-kit.new-name"))
                                            .replace("<name>", var5.getDisplayName()));
                        } else if (var1.getSlot() == 4) {
                            this.plugin.getPlayerKitsHandler().openCustomKit(var3);
                        } else if (var1.getSlot() == 3) {
                            BattleKit var15 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            ItemStack var19 = var15.getIcon();
                            int var23 = MaterialIdRemake.getFakeId(var19.getType()) - 1;
                            ItemStack var7;
                            for (var7 = new ItemStack(MaterialIdRemake.fromFakeId(var23));
                                    var7.getType() == null || var7.getType() == Material.AIR;
                                    var7 = new ItemStack(MaterialIdRemake.fromFakeId(var23))) {
                                if (--var23 < 1) {
                                    return;
                                }
                            }
                            ItemMeta var8 = var7.getItemMeta();
                            var8.setDisplayName(var15.getFancyName());
                            var7.setItemMeta(var8);
                            var15.setIcon(var7);
                            var1.getInventory().setItem(4, var7);
                            SoundManager.playSoundForPlayer(
                                    var3, var3.getLocation(), "CHICKEN_EGG_POP", 1.0F, 0.7F);
                        } else if (var1.getSlot() == 5) {
                            BattleKit var16 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            ItemStack var20 = var16.getIcon();
                            int var24 = MaterialIdRemake.getFakeId(var20.getType()) + 1;
                            ItemStack var39;
                            for (var39 = new ItemStack(MaterialIdRemake.fromFakeId(var24));
                                    var39.getType() == null || var39.getType() == Material.AIR;
                                    var39 = new ItemStack(MaterialIdRemake.fromFakeId(var24))) {
                                if (++var24 > 450) {
                                    return;
                                }
                            }
                            ItemMeta var52 = var39.getItemMeta();
                            var52.setDisplayName(var16.getFancyName());
                            var39.setItemMeta(var52);
                            var16.setIcon(var39);
                            var1.getInventory().setItem(4, var39);
                            SoundManager.playSoundForPlayer(
                                    var3, var3.getLocation(), "CHICKEN_EGG_POP", 1.0F, 0.7F);
                        }
                    } else if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.main-title")))) {
                        var1.setCancelled(true);
                        String var17 =
                                this.plugin
                                        .translateMessageLines(var3, "yes-or-true", false, null)[0];
                        String var21 =
                                this.plugin
                                        .translateMessageLines(var3, "no-or-false", false, null)[0];
                        if (var1.getSlot() == 5) {
                            if (!PermissionsManager.hasPermission(
                                    var3, Permission.CUSTOM_KIT_COMBO)) {
                                this.plugin.sendMessage(var3, "no-permission");
                                return;
                            }
                            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var3);
                            BattleKit var25 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            var25.setCombo(!var25.isCombo());
                            ItemMeta var40 = var2.getItemMeta();
                            var40.setDisplayName(
                                    CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString("custom-kit.combo"))
                                            .replace(
                                                    "<value>",
                                                    (var25.isCombo() + "")
                                                            .replace("true", var17)
                                                            .replace("false", var21)));
                            var2.setItemMeta(var40);
                        } else if (var1.getSlot() == 6) {
                            if (!PermissionsManager.hasPermission(
                                    var3, Permission.CUSTOM_KIT_HORSE)) {
                                this.plugin.sendMessage(var3, "no-permission");
                                return;
                            }
                            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var3);
                            BattleKit var26 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            var26.setHorse(!var26.isHorse());
                            ItemMeta var41 = var2.getItemMeta();
                            var41.setDisplayName(
                                    CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString("custom-kit.horse"))
                                            .replace("<value>", var26.isHorse() ? var17 : var21));
                            var2.setItemMeta(var41);
                        } else if (var1.getSlot() == 7) {
                            if (!PermissionsManager.hasPermission(
                                    var3, Permission.CUSTOM_KIT_BUILD)) {
                                this.plugin.sendMessage(var3, "no-permission");
                                return;
                            }
                            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var3);
                            BattleKit var27 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            var27.setBuild(!var27.isBuild());
                            ItemMeta var42 = var2.getItemMeta();
                            var42.setDisplayName(
                                    CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString("custom-kit.build"))
                                            .replace("<value>", var27.isBuild() ? var17 : var21));
                            var2.setItemMeta(var42);
                        } else if (var1.getSlot() == 8) {
                            if (!PermissionsManager.hasPermission(
                                    var3, Permission.CUSTOM_KIT_BOW)) {
                                this.plugin.sendMessage(var3, "no-permission");
                                return;
                            }
                            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var3);
                            BattleKit var28 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            var28.setOnlyBow(!var28.isOnlyBow());
                            ItemMeta var43 = var2.getItemMeta();
                            var43.setDisplayName(
                                    CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString("custom-kit.bow"))
                                            .replace("<value>", var28.isOnlyBow() ? var17 : var21));
                            var2.setItemMeta(var43);
                        } else if (var1.getSlot() == 4) {
                            BattleKit var29 =
                                    this.plugin
                                            .getPlayerKitsHandler()
                                            .getPlayerKits(var3)
                                            .getCustomKit();
                            Inventory var44 =
                                    Bukkit.createInventory(
                                            null,
                                            54,
                                            CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString(
                                                                    "custom-kit.custom-kit-name")));
                            for (int var53 = 0; var53 < 9; var53++) {
                                if (var53 == 3) {
                                    var44.setItem(
                                            var53,
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    ChatColor.DARK_PURPLE + "<-",
                                                    (byte) 2));
                                } else if (var53 == 5) {
                                    var44.setItem(
                                            var53,
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    ChatColor.DARK_PURPLE + "->",
                                                    (byte) 2));
                                } else {
                                    var44.setItem(
                                            var53,
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE, " "));
                                }
                            }
                            var44.setItem(
                                    4,
                                    ItemStackUtil.createItem(
                                            var29.getIcon().getType(), var29.getName()));
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "A")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "B")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "C")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "D")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "E")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "F")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "G")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "H")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "I")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "J")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "K")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "L")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "M")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "N")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "O")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "P")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "Q")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "R")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "S")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "T")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "U")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "V")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "W")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "X")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "Y")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "Z")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "Ä")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "Ö")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "Å")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "0")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "1")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "2")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "3")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "4")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "5")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "6")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "7")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "8")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "9")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "&")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "#")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "-")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_BUTTON,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "_")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.STONE_PLATE,
                                                ChatColor.BLUE + "" + ChatColor.BOLD + "SPACE")
                                    });
                            var44.addItem(
                                    new ItemStack[] {
                                        ItemStackUtil.createItem(
                                                Material.BEDROCK, ChatColor.RED + "DELETE NAME")
                                    });
                            var3.openInventory(var44);
                        } else if (var1.getSlot() > 17) {
                            if (var2.getType() != Material.STAINED_GLASS_PANE) {
                                if (var1.getClick() == ClickType.SHIFT_LEFT) {
                                    BattleKit var32 =
                                            this.plugin
                                                    .getPlayerKitsHandler()
                                                    .getPlayerKits(var3)
                                                    .getCustomKit();
                                    int var50 = var1.getSlot() - 18;
                                    int var59 = var32.getInventory().get(var50).getAmount() + 1;
                                    if (var59 > 64) {
                                        var59 = 1;
                                    }
                                    if (var59 < 1) {
                                        var59 = 64;
                                    }
                                    var2.setAmount(var59);
                                    var32.getInventory().set(var50, var2);
                                    return;
                                }
                                if (var1.getClick() == ClickType.SHIFT_RIGHT) {
                                    BattleKit var31 =
                                            this.plugin
                                                    .getPlayerKitsHandler()
                                                    .getPlayerKits(var3)
                                                    .getCustomKit();
                                    int var49 = var1.getSlot() - 18;
                                    int var58 = var31.getInventory().get(var49).getAmount() - 1;
                                    if (var58 > 64) {
                                        var58 = 1;
                                    }
                                    if (var58 < 1) {
                                        var58 = 64;
                                    }
                                    var2.setAmount(var58);
                                    var31.getInventory().set(var49, var2);
                                    return;
                                }
                            }
                            Inventory var30 =
                                    Bukkit.createInventory(
                                            null,
                                            54,
                                            CommonUtil.translateColors(
                                                            this.plugin
                                                                    .getConfiguration()
                                                                    .getString("custom-kit.item"))
                                                    + (var1.getSlot() - 17));
                            if (this.plugin
                                            .getConfiguration()
                                            .getBoolean("custom-kit.use-custom-items")
                                    && this.plugin.getConfiguration().get("custom-kit.items")
                                            != null) {
                                for (Object var57 :
                                        this.plugin
                                                .getConfiguration()
                                                .getList("custom-kit.items")) {
                                    if (var57 != null && var57 instanceof ItemStack) {
                                        var30.addItem(new ItemStack[] {(ItemStack) var57});
                                    }
                                }
                            } else {
                                var30.addItem(new ItemStack[] {new ItemStack(Material.WOOD_SWORD)});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.STONE_SWORD)});
                                var30.addItem(new ItemStack[] {new ItemStack(Material.IRON_SWORD)});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.DIAMOND_SWORD)});
                                var30.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("NETHERITE_SWORD")
                                        });
                                var30.addItem(
                                        new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_SWORD")});
                                for (int var45 = 1; var45 < 6; var45++) {
                                    ItemStack var54 =
                                            ItemStackUtil.createItemOrNull("NETHERITE_SWORD");
                                    if (var54 == null) {
                                        var54 = new ItemStack(Material.DIAMOND_SWORD);
                                    }
                                    var54.addEnchantment(Enchantment.DAMAGE_ALL, var45);
                                    var30.addItem(new ItemStack[] {var54});
                                }
                                var30.addItem(new ItemStack[] {new ItemStack(Material.WOOD_AXE)});
                                var30.addItem(new ItemStack[] {new ItemStack(Material.GOLD_AXE)});
                                var30.addItem(new ItemStack[] {new ItemStack(Material.STONE_AXE)});
                                var30.addItem(new ItemStack[] {new ItemStack(Material.IRON_AXE)});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.DIAMOND_AXE)});
                                var30.addItem(
                                        new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_AXE")});
                                var30.addItem(
                                        new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_AXE")});
                                var30.addItem(new ItemStack[] {new ItemStack(Material.BOW)});
                                for (int var46 = 1; var46 < 6; var46++) {
                                    ItemStack var55 = new ItemStack(Material.BOW);
                                    var55.addEnchantment(Enchantment.ARROW_DAMAGE, var46);
                                    var30.addItem(new ItemStack[] {var55});
                                }
                                var30.addItem(new ItemStack[] {new ItemStack(Material.ARROW, 64)});
                                var30.addItem(new ItemStack[] {new ItemStack(Material.BOWL, 32)});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.RED_MUSHROOM, 32)});
                                var30.addItem(
                                        new ItemStack[] {
                                            new ItemStack(Material.BROWN_MUSHROOM, 32)
                                        });
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.MUSHROOM_SOUP)});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.GOLDEN_APPLE, 8)});
                                ItemStack var47 = new ItemStack(Material.GOLDEN_APPLE);
                                var47.setDurability((short) 1);
                                var30.addItem(new ItemStack[] {var47});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.COOKED_BEEF, 64)});
                                var30.addItem(
                                        new ItemStack[] {new ItemStack(Material.ENDER_PEARL, 16)});
                                var30.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    CommonUtil.translateColors(
                                                            this.plugin
                                                                    .getConfiguration()
                                                                    .getString("custom-kit.air")),
                                                    (byte) 1)
                                        });
                                try {
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.SPEED, 1, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.SPEED, 2, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.STRENGTH, 1, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.STRENGTH, 2, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(
                                                        PotionType.FIRE_RESISTANCE, 1, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.REGEN, 1, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.REGEN, 2, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(PotionType.JUMP, 2, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(
                                                        PotionType.INVISIBILITY, 1, false)
                                            });
                                    var30.addItem(
                                            new ItemStack[] {
                                                this.createPotionItem(
                                                        PotionType.INSTANT_HEAL, 2, false)
                                            });
                                    PotionType[] var56 =
                                            new PotionType[] {
                                                PotionType.INSTANT_DAMAGE,
                                                PotionType.SLOWNESS,
                                                PotionType.POISON,
                                                PotionType.WEAKNESS,
                                                PotionType.INSTANT_HEAL
                                            };
                                    for (PotionType var12 : var56) {
                                        var30.addItem(
                                                new ItemStack[] {
                                                    this.createPotionItem(var12, 1, true)
                                                });
                                        var30.addItem(
                                                new ItemStack[] {
                                                    this.createPotionItem(var12, 2, true)
                                                });
                                    }
                                } catch (Exception var14) {
                                    if (SPDebugger.Companion.getTRACE()) {
                                        var14.printStackTrace();
                                    }
                                }
                            }
                            var3.openInventory(var30);
                        } else {
                            if (!PermissionsManager.hasPermission(
                                    var3, Permission.CUSTOM_KIT_ARMOR)) {
                                this.plugin.sendMessage(var3, "no-permission");
                                return;
                            }
                            if (var1.getSlot() == 0) {
                                Inventory var33 =
                                        Bukkit.createInventory(
                                                null,
                                                27,
                                                CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString("custom-kit.helmets")));
                                var33.addItem(
                                        new ItemStack[] {new ItemStack(Material.LEATHER_HELMET)});
                                var33.addItem(
                                        new ItemStack[] {new ItemStack(Material.GOLD_HELMET)});
                                var33.addItem(
                                        new ItemStack[] {new ItemStack(Material.CHAINMAIL_HELMET)});
                                var33.addItem(
                                        new ItemStack[] {new ItemStack(Material.IRON_HELMET)});
                                var33.addItem(
                                        new ItemStack[] {new ItemStack(Material.DIAMOND_HELMET)});
                                var33.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("NETHERITE_HELMET")
                                        });
                                var33.addItem(
                                        new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_HELMET")});
                                var33.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    CommonUtil.translateColors(
                                                            this.plugin
                                                                    .getConfiguration()
                                                                    .getString("custom-kit.air")),
                                                    (byte) 1)
                                        });
                                this.populateArmorEnchantments(var33, false);
                                var3.openInventory(var33);
                            } else if (var1.getSlot() == 1) {
                                Inventory var34 =
                                        Bukkit.createInventory(
                                                null,
                                                27,
                                                CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString(
                                                                        "custom-kit.chestplates")));
                                var34.addItem(
                                        new ItemStack[] {
                                            new ItemStack(Material.LEATHER_CHESTPLATE)
                                        });
                                var34.addItem(
                                        new ItemStack[] {new ItemStack(Material.GOLD_CHESTPLATE)});
                                var34.addItem(
                                        new ItemStack[] {
                                            new ItemStack(Material.CHAINMAIL_CHESTPLATE)
                                        });
                                var34.addItem(
                                        new ItemStack[] {new ItemStack(Material.IRON_CHESTPLATE)});
                                var34.addItem(
                                        new ItemStack[] {
                                            new ItemStack(Material.DIAMOND_CHESTPLATE)
                                        });
                                var34.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("NETHERITE_CHESTPLATE")
                                        });
                                var34.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("COPPER_CHESTPLATE")
                                        });
                                var34.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    CommonUtil.translateColors(
                                                            this.plugin
                                                                    .getConfiguration()
                                                                    .getString("custom-kit.air")),
                                                    (byte) 1)
                                        });
                                this.populateArmorEnchantments(var34, false);
                                var3.openInventory(var34);
                            } else if (var1.getSlot() == 2) {
                                Inventory var35 =
                                        Bukkit.createInventory(
                                                null,
                                                27,
                                                CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString("custom-kit.leggings")));
                                var35.addItem(
                                        new ItemStack[] {new ItemStack(Material.LEATHER_LEGGINGS)});
                                var35.addItem(
                                        new ItemStack[] {new ItemStack(Material.GOLD_LEGGINGS)});
                                var35.addItem(
                                        new ItemStack[] {
                                            new ItemStack(Material.CHAINMAIL_LEGGINGS)
                                        });
                                var35.addItem(
                                        new ItemStack[] {new ItemStack(Material.IRON_LEGGINGS)});
                                var35.addItem(
                                        new ItemStack[] {new ItemStack(Material.DIAMOND_LEGGINGS)});
                                var35.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("NETHERITE_LEGGINGS")
                                        });
                                var35.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("COPPER_LEGGINGS")
                                        });
                                var35.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    CommonUtil.translateColors(
                                                            this.plugin
                                                                    .getConfiguration()
                                                                    .getString("custom-kit.air")),
                                                    (byte) 1)
                                        });
                                this.populateArmorEnchantments(var35, false);
                                var3.openInventory(var35);
                            } else if (var1.getSlot() == 3) {
                                Inventory var36 =
                                        Bukkit.createInventory(
                                                null,
                                                36,
                                                CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString("custom-kit.boots")));
                                var36.addItem(
                                        new ItemStack[] {new ItemStack(Material.LEATHER_BOOTS)});
                                var36.addItem(new ItemStack[] {new ItemStack(Material.GOLD_BOOTS)});
                                var36.addItem(
                                        new ItemStack[] {new ItemStack(Material.CHAINMAIL_BOOTS)});
                                var36.addItem(new ItemStack[] {new ItemStack(Material.IRON_BOOTS)});
                                var36.addItem(
                                        new ItemStack[] {new ItemStack(Material.DIAMOND_BOOTS)});
                                var36.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.itemOrAir("NETHERITE_BOOTS")
                                        });
                                var36.addItem(
                                        new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_BOOTS")});
                                var36.addItem(
                                        new ItemStack[] {
                                            ItemStackUtil.createItem(
                                                    Material.STAINED_GLASS_PANE,
                                                    CommonUtil.translateColors(
                                                            this.plugin
                                                                    .getConfiguration()
                                                                    .getString("custom-kit.air")),
                                                    (byte) 1)
                                        });
                                this.populateArmorEnchantments(var36, true);
                                var3.openInventory(var36);
                            }
                        }
                    }
                    if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.helmets")))) {
                        this.handleArmorSelection(var1, BattleKit::setHelmet);
                    } else if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.chestplates")))) {
                        this.handleArmorSelection(var1, BattleKit::setChestplate);
                    } else if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.leggings")))) {
                        this.handleArmorSelection(var1, BattleKit::setLeggings);
                    } else if (var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.boots")))) {
                        this.handleArmorSelection(var1, BattleKit::setBoots);
                    } else if (var1.getView()
                            .getTitle()
                            .contains(
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("custom-kit.item")))) {
                        var1.setCancelled(true);
                        this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var3);
                        BattleKit var18 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var3)
                                        .getCustomKit();
                        String var22 =
                                var1.getView()
                                        .getTitle()
                                        .replace(
                                                CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString("custom-kit.item")),
                                                "");
                        if (var1.getClick() != ClickType.SHIFT_LEFT
                                && var1.getClick() != ClickType.SHIFT_RIGHT) {
                            try {
                                int var38 = Integer.parseInt(var22) - 1;
                                if (var2.getType().equals(Material.STAINED_GLASS_PANE)) {
                                    var18.getInventory().set(var38, new ItemStack(Material.AIR));
                                } else {
                                    var18.getInventory().set(var38, var2);
                                }
                            } catch (Exception var13) {
                            }
                        } else {
                            for (int var37 = 0; var37 < var18.getInventory().size(); var37++) {
                                ItemStack var51 = var18.getInventory().get(var37);
                                if (var51 == null
                                        || var51.getType() == Material.AIR
                                        || var2.getType() == Material.STAINED_GLASS_PANE
                                                && var2.getItemMeta().hasDisplayName()) {
                                    if (var2.getType().equals(Material.STAINED_GLASS_PANE)
                                            && var2.getItemMeta().hasDisplayName()) {
                                        var18.getInventory()
                                                .set(var37, new ItemStack(Material.AIR));
                                    } else {
                                        var18.getInventory().set(var37, var2);
                                    }
                                }
                            }
                        }
                        this.plugin.getPlayerKitsHandler().openCustomKit(var3);
                    }
                }
            }
        }
    }

    private void handleArmorSelection(
            InventoryClickEvent var1, BiConsumer<BattleKit, ItemStack> var2) {
        ItemStack var3 = var1.getCurrentItem();
        Player var4 = (Player) var1.getWhoClicked();
        var1.setCancelled(true);
        if (var3.getType() == Material.ENCHANTED_BOOK) {
            int var5 = var1.getSlot() % 9;
            boolean var6 = var1.getSlot() >= 18 && var1.getSlot() < 27;
            boolean var7 = var1.getSlot() >= 27 && var1.getSlot() < 36;
            for (ItemStack var11 : var1.getInventory().getContents()) {
                if (var11 != null
                        && var11.getType() != Material.ENCHANTED_BOOK
                        && var11.getType() != Material.STAINED_GLASS_PANE) {
                    if (var5 == 0) {
                        if (var7) {
                            var11.removeEnchantment(Enchantment.PROTECTION_FALL);
                        } else if (var6) {
                            var11.removeEnchantment(Enchantment.DURABILITY);
                        } else {
                            var11.removeEnchantment(Enchantment.PROTECTION_ENVIRONMENTAL);
                        }
                    } else if (var7) {
                        var11.addUnsafeEnchantment(Enchantment.PROTECTION_FALL, var5);
                    } else if (var6) {
                        var11.addUnsafeEnchantment(Enchantment.DURABILITY, var5);
                    } else {
                        var11.addUnsafeEnchantment(Enchantment.PROTECTION_ENVIRONMENTAL, var5);
                    }
                }
            }
        } else {
            if (var3.getType() == Material.STAINED_GLASS_PANE) {
                var3 = new ItemStack(Material.AIR);
            }
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(var4);
            BattleKit var12 = this.plugin.getPlayerKitsHandler().getPlayerKits(var4).getCustomKit();
            var2.accept(var12, var3);
            this.plugin.getPlayerKitsHandler().openCustomKit(var4);
        }
    }

    private ItemStack createPotionItem(PotionType var1, int var2, boolean var3) {
        SPDebugger.Companion.trace(
                "Creating potion: " + var1 + ", level: " + var2 + ", splash: " + var3);
        if (this.allowCustomKitEnchanting) {
            return new Potion(var1, var2, var3, var2 == 1).toItemStack(1);
        }
        ItemStack var4 = ItemStackUtil.createItemOrNull(var3 ? "SPLASH_POTION" : "POTION");
        PotionMeta var5 = (PotionMeta) var4.getItemMeta();
        var5.addCustomEffect(
                new PotionEffect(
                        var1.getEffectType(), this.getPotionDurability(var1, var2, var3), var2 - 1),
                true);
        var4.setItemMeta(var5);
        return var4;
    }

    private int getPotionDurability(PotionType var1, int var2, boolean var3) {
        if (var1 != PotionType.INSTANT_HEAL && var1 != PotionType.INSTANT_DAMAGE) {
            int var4;
            switch (var1.toString()) {
                case "HEALING":
                case "HARMING":
                    return 1;
                case "FIRE_RESISTANCE":
                    var4 = var2 == 1 ? 9600 : 4800;
                    break;
                case "NIGHT_VISION":
                case "INVISIBILITY":
                case "WATER_BREATHING":
                    var4 = var2 == 1 ? 9600 : 3600;
                    break;
                case "SPEED":
                case "SLOWNESS":
                case "JUMP":
                case "STRENGTH":
                case "WEAKNESS":
                    var4 = var2 == 1 ? 9600 : 3600;
                    break;
                case "REGEN":
                    var4 = var2 == 1 ? 5400 : 450;
                    break;
                case "POISON":
                    var4 = var2 == 1 ? 1800 : 450;
                    break;
                case "SLOW_FALLING":
                    var4 = var2 == 1 ? 9600 : 3600;
                    break;
                case "TURTLE_MASTER":
                    var4 = var2 == 1 ? 800 : 400;
                    break;
                case "LUCK":
                    var4 = var2 == 1 ? 12000 : 6000;
                    break;
                default:
                    var4 = var2 == 1 ? 9600 : 3600;
            }
            if (var2 == 2 && var4 > 1) {
                var4 /= 2;
            }
            if (var3 && var4 > 1) {
                var4 = (int) (var4 * 0.75);
            }
            return Math.max(1, var4);
        } else {
            return 1;
        }
    }

    private ItemStack createEnchantmentBook(Enchantment var1, int var2) {
        ItemStack var3 = new ItemStack(Material.ENCHANTED_BOOK);
        var3.addUnsafeEnchantment(var1, var2);
        return var3;
    }

    private void populateArmorEnchantments(Inventory var1, boolean var2) {
        var1.setItem(9, new ItemStack(Material.ENCHANTED_BOOK));
        var1.setItem(18, new ItemStack(Material.ENCHANTED_BOOK));
        for (int var3 = 1; var3 < 5; var3++) {
            var1.setItem(
                    9 + var3,
                    this.createEnchantmentBook(Enchantment.PROTECTION_ENVIRONMENTAL, var3));
        }
        for (int var4 = 1; var4 < 4; var4++) {
            var1.setItem(18 + var4, this.createEnchantmentBook(Enchantment.DURABILITY, var4));
        }
        if (var2) {
            var1.setItem(27, new ItemStack(Material.ENCHANTED_BOOK));
            for (int var5 = 1; var5 < 5; var5++) {
                var1.setItem(
                        27 + var5, this.createEnchantmentBook(Enchantment.PROTECTION_FALL, var5));
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent var1) {
        if (var1.getPlayer() instanceof Player
                && var1.getView().getTitle().equals("Edit Custom Kit Items")) {
            Player var2 = (Player) var1.getPlayer();
            ArrayList var3 = new ArrayList();
            for (ItemStack var7 : var1.getInventory().getContents()) {
                if (ItemStackUtil.isValid(var7)) {
                    var3.add(var7);
                }
            }
            this.plugin.getConfiguration().set("custom-kit.items", var3);
            this.plugin.getConfiguration().set("custom-kit.use-custom-items", true);
            this.plugin.saveConfig();
            var2.sendMessage(ChatColor.RED + "Saved custom kit items and enabled custom items!");
        }
    }
}
