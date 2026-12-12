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

    public CustomKitListener(StrikePractice plugin) {
        this.plugin = plugin;
        try {
            Class.forName("org.bukkit.potion.Potion");
            this.allowCustomKitEnchanting = true;
        } catch (ClassNotFoundException classNotFoundException) {
            if (SPDebugger.Companion.getTRACE()) {
                classNotFoundException.printStackTrace();
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        ItemStack clickedItem = event.getCurrentItem();
        Player whoClicked = (Player) event.getWhoClicked();
        if (event.getClickedInventory() == whoClicked.getInventory()
                || !ItemStackUtil.isValid(event.getCurrentItem())) {
            return;
        }
        if (event.getView().getTitle().equals(kitText("custom-kit.custom-kit-name"))) {
            if (handleNameEditor(event, clickedItem, whoClicked)) {
                return;
            }
        } else if (event.getView().getTitle().equals(kitText("custom-kit.main-title"))) {
            if (handleMainMenu(event, clickedItem, whoClicked)) {
                return;
            }
        }
        if (event.getView().getTitle().equals(kitText("custom-kit.helmets"))) {
            this.handleArmorSelection(event, BattleKit::setHelmet);
        } else if (event.getView().getTitle().equals(kitText("custom-kit.chestplates"))) {
            this.handleArmorSelection(event, BattleKit::setChestplate);
        } else if (event.getView().getTitle().equals(kitText("custom-kit.leggings"))) {
            this.handleArmorSelection(event, BattleKit::setLeggings);
        } else if (event.getView().getTitle().equals(kitText("custom-kit.boots"))) {
            this.handleArmorSelection(event, BattleKit::setBoots);
        } else if (event.getView().getTitle().contains(kitText("custom-kit.item"))) {
            handleItemSelection(event, clickedItem, whoClicked);
        }
    }

    private void handleArmorSelection(InventoryClickEvent event, BiConsumer<BattleKit, ItemStack> biConsumer) {
        ItemStack clickedItem = event.getCurrentItem();
        Player whoClicked = (Player) event.getWhoClicked();
        event.setCancelled(true);
        if (clickedItem.getType() == Material.ENCHANTED_BOOK) {
            int column = event.getSlot() % 9;
            boolean armorRow = event.getSlot() >= 18 && event.getSlot() < 27;
            boolean enchantmentRow = event.getSlot() >= 27 && event.getSlot() < 36;
            for (ItemStack item : event.getInventory().getContents()) {
                if (item != null && item.getType() != Material.ENCHANTED_BOOK
                        && item.getType() != Material.STAINED_GLASS_PANE) {
                    if (column == 0) {
                        if (enchantmentRow) {
                            item.removeEnchantment(Enchantment.PROTECTION_FALL);
                        } else if (armorRow) {
                            item.removeEnchantment(Enchantment.DURABILITY);
                        } else {
                            item.removeEnchantment(Enchantment.PROTECTION_ENVIRONMENTAL);
                        }
                    } else if (enchantmentRow) {
                        item.addUnsafeEnchantment(Enchantment.PROTECTION_FALL, column);
                    } else if (armorRow) {
                        item.addUnsafeEnchantment(Enchantment.DURABILITY, column);
                    } else {
                        item.addUnsafeEnchantment(Enchantment.PROTECTION_ENVIRONMENTAL, column);
                    }
                }
            }
        } else {
            if (clickedItem.getType() == Material.STAINED_GLASS_PANE) {
                clickedItem = new ItemStack(Material.AIR);
            }
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            biConsumer.accept(customKit, clickedItem);
            this.plugin.getPlayerKitsHandler().openCustomKit(whoClicked);
        }
    }

    private ItemStack createPotionItem(PotionType potionType, int level, boolean splash) {
        SPDebugger.Companion.trace("Creating potion: " + potionType + ", level: " + level + ", splash: " + splash);
        if (this.allowCustomKitEnchanting) {
            return new Potion(potionType, level, splash, level == 1).toItemStack(1);
        }
        ItemStack itemOrNull = ItemStackUtil.createItemOrNull(splash ? "SPLASH_POTION" : "POTION");
        PotionMeta potionMeta = (PotionMeta) itemOrNull.getItemMeta();
        potionMeta.addCustomEffect(new PotionEffect(potionType.getEffectType(),
                this.getPotionDurability(potionType, level, splash), level - 1), true);
        itemOrNull.setItemMeta(potionMeta);
        return itemOrNull;
    }

    private int getPotionDurability(PotionType potionType, int level, boolean splash) {
        if (!(potionType != PotionType.INSTANT_HEAL && potionType != PotionType.INSTANT_DAMAGE)) {
            return 1;
        }

        int duration;
        switch (potionType.toString()) {
            case "HEALING":
            case "HARMING":
                return 1;
            case "FIRE_RESISTANCE":
                duration = level == 1 ? 9600 : 4800;
                break;
            case "NIGHT_VISION":
            case "INVISIBILITY":
            case "WATER_BREATHING":
                duration = level == 1 ? 9600 : 3600;
                break;
            case "SPEED":
            case "SLOWNESS":
            case "JUMP":
            case "STRENGTH":
            case "WEAKNESS":
                duration = level == 1 ? 9600 : 3600;
                break;
            case "REGEN":
                duration = level == 1 ? 5400 : 450;
                break;
            case "POISON":
                duration = level == 1 ? 1800 : 450;
                break;
            case "SLOW_FALLING":
                duration = level == 1 ? 9600 : 3600;
                break;
            case "TURTLE_MASTER":
                duration = level == 1 ? 800 : 400;
                break;
            case "LUCK":
                duration = level == 1 ? 12000 : 6000;
                break;
            default:
                duration = level == 1 ? 9600 : 3600;
        }
        if (level == 2 && duration > 1) {
            duration /= 2;
        }
        if (splash && duration > 1) {
            duration = (int) (duration * 0.75);
        }
        return Math.max(1, duration);
    }

    private ItemStack createEnchantmentBook(Enchantment enchantment, int level) {
        ItemStack item = new ItemStack(Material.ENCHANTED_BOOK);
        item.addUnsafeEnchantment(enchantment, level);
        return item;
    }

    private void populateArmorEnchantments(Inventory inventory, boolean includeFeatherFalling) {
        inventory.setItem(9, new ItemStack(Material.ENCHANTED_BOOK));
        inventory.setItem(18, new ItemStack(Material.ENCHANTED_BOOK));
        for (int index = 1; index < 5; index++) {
            inventory.setItem(9 + index, this.createEnchantmentBook(Enchantment.PROTECTION_ENVIRONMENTAL, index));
        }
        for (int i = 1; i < 4; i++) {
            inventory.setItem(18 + i, this.createEnchantmentBook(Enchantment.DURABILITY, i));
        }
        if (!includeFeatherFalling) {
            return;
        }

        inventory.setItem(27, new ItemStack(Material.ENCHANTED_BOOK));
        for (int j = 1; j < 5; j++) {
            inventory.setItem(27 + j, this.createEnchantmentBook(Enchantment.PROTECTION_FALL, j));
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player && event.getView().getTitle().equals("Edit Custom Kit Items"))) {
            return;
        }

        Player player = (Player) event.getPlayer();
        ArrayList<ItemStack> items = new ArrayList<>();
        for (ItemStack item : event.getInventory().getContents()) {
            if (ItemStackUtil.isValid(item)) {
                items.add(item);
            }
        }
        this.plugin.getConfiguration().set("custom-kit.items", items);
        this.plugin.getConfiguration().set("custom-kit.use-custom-items", true);
        this.plugin.saveConfig();
        player.sendMessage(ChatColor.RED + "Saved custom kit items and enabled custom items!");
    }

    private void openNameEditor(Player whoClicked) {
        BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
        Inventory inventory = Bukkit.createInventory(null, 54, kitText("custom-kit.custom-kit-name"));
        for (int index = 0; index < 9; index++) {
            if (index == 3) {
                inventory.setItem(index, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE,
                        ChatColor.DARK_PURPLE + "<-", (byte) 2));
            } else if (index == 5) {
                inventory.setItem(index, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE,
                        ChatColor.DARK_PURPLE + "->", (byte) 2));
            } else {
                inventory.setItem(index, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " "));
            }
        }
        inventory.setItem(4, ItemStackUtil.createItem(customKit.getIcon().getType(), customKit.getName()));
        String[] keys = {
            "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
            "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z",
            "Ä", "Ö", "Å",
            "0", "1", "2", "3", "4", "5", "6", "7", "8", "9",
            "&", "#", "-", "_"
        };
        for (String key : keys) {
            String label = ChatColor.BLUE + "" + ChatColor.BOLD + key;
            inventory.addItem(new ItemStack[] {ItemStackUtil.createItem(Material.STONE_BUTTON, label)});
        }
        inventory.addItem(new ItemStack[] {
            ItemStackUtil.createItem(Material.STONE_PLATE, ChatColor.BLUE + "" + ChatColor.BOLD + "SPACE")
        });
        inventory.addItem(new ItemStack[] {
            ItemStackUtil.createItem(Material.BEDROCK, ChatColor.RED + "DELETE NAME")
        });
        whoClicked.openInventory(inventory);
    }

    private boolean handleNameEditor(InventoryClickEvent event, ItemStack clickedItem, Player whoClicked) {
        event.setCancelled(true);
        if (event.getSlot() > 8) {
            ItemStack item = event.getClickedInventory().getContents()[4];
            ItemMeta meta = item.getItemMeta();
            if (!meta.hasDisplayName()) {
                meta.setDisplayName("");
            }
            if (meta.getDisplayName().length() < 32) {
                meta.setDisplayName(CommonUtil.translateColors(meta.getDisplayName() + clickedItem.getItemMeta()
                        .getDisplayName().replace(ChatColor.BLUE + "" + ChatColor.BOLD, "").replace("SPACE", " ")));
            }
            if (clickedItem.getItemMeta().getDisplayName().equals(ChatColor.RED + "DELETE NAME")) {
                meta.setDisplayName("");
            }
            item.setItemMeta(meta);
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            if (meta.getDisplayName() != null && !meta.getDisplayName().equals("")) {
                customKit.setName(meta.getDisplayName());
                customKit.setIcon(ItemStackUtil.createItem(customKit.getIcon().getType(), customKit.getName()));
            }
            whoClicked.sendMessage(kitText("custom-kit.new-name").replace("<name>", meta.getDisplayName()));
        } else if (event.getSlot() == 4) {
            this.plugin.getPlayerKitsHandler().openCustomKit(whoClicked);
        } else if (event.getSlot() == 3) {
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            ItemStack icon = customKit.getIcon();
            int materialId = MaterialIdRemake.getFakeId(icon.getType()) - 1;
            ItemStack item;
            for (item = new ItemStack(MaterialIdRemake.fromFakeId(materialId));
            item.getType() == null || item.getType() == Material.AIR;
            item = new ItemStack(MaterialIdRemake.fromFakeId(materialId))) {
                if (--materialId < 1) {
                    return true;
                }
            }
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(customKit.getFancyName());
            item.setItemMeta(meta);
            customKit.setIcon(item);
            event.getInventory().setItem(4, item);
            SoundManager.playSoundForPlayer(whoClicked, whoClicked.getLocation(), "CHICKEN_EGG_POP", 1.0F, 0.7F);
        } else if (event.getSlot() == 5) {
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            ItemStack icon = customKit.getIcon();
            int count = MaterialIdRemake.getFakeId(icon.getType()) + 1;
            ItemStack item;
            for (item = new ItemStack(MaterialIdRemake.fromFakeId(count));
            item.getType() == null || item.getType() == Material.AIR;
            item = new ItemStack(MaterialIdRemake.fromFakeId(count))) {
                if (++count > 450) {
                    return true;
                }
            }
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(customKit.getFancyName());
            item.setItemMeta(meta);
            customKit.setIcon(item);
            event.getInventory().setItem(4, item);
            SoundManager.playSoundForPlayer(whoClicked, whoClicked.getLocation(), "CHICKEN_EGG_POP", 1.0F, 0.7F);
        }

        return false;
    }

    private boolean handleItemSlot(InventoryClickEvent event, ItemStack clickedItem, Player whoClicked) {
        if (clickedItem.getType() != Material.STAINED_GLASS_PANE) {
            if (event.getClick() == ClickType.SHIFT_LEFT) {
                BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
                int slot = event.getSlot() - 18;
                int occupied = customKit.getInventory().get(slot).getAmount() + 1;
                if (occupied > 64) {
                    occupied = 1;
                }
                if (occupied < 1) {
                    occupied = 64;
                }
                clickedItem.setAmount(occupied);
                customKit.getInventory().set(slot, clickedItem);
                return true;
            }
            if (event.getClick() == ClickType.SHIFT_RIGHT) {
                BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
                int slot = event.getSlot() - 18;
                int occupied = customKit.getInventory().get(slot).getAmount() - 1;
                if (occupied > 64) {
                    occupied = 1;
                }
                if (occupied < 1) {
                    occupied = 64;
                }
                clickedItem.setAmount(occupied);
                customKit.getInventory().set(slot, clickedItem);
                return true;
            }
        }
        Inventory inventory = Bukkit.createInventory(null, 54, kitText("custom-kit.item") + (event.getSlot() - 17));
        if (this.plugin.getConfiguration().getBoolean("custom-kit.use-custom-items")
                && this.plugin.getConfiguration().get("custom-kit.items") != null) {
            for (Object configuredItem : this.plugin.getConfiguration().getList("custom-kit.items")) {
                if (configuredItem != null && configuredItem instanceof ItemStack) {
                    inventory.addItem(new ItemStack[] {(ItemStack) configuredItem});
                }
            }
        } else {
            inventory.addItem(new ItemStack[] {new ItemStack(Material.WOOD_SWORD)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.STONE_SWORD)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.IRON_SWORD)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.DIAMOND_SWORD)});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_SWORD")});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_SWORD")});
            for (int index = 1; index < 6; index++) {
                ItemStack itemOrNull = ItemStackUtil.createItemOrNull("NETHERITE_SWORD");
                if (itemOrNull == null) {
                    itemOrNull = new ItemStack(Material.DIAMOND_SWORD);
                }
                itemOrNull.addEnchantment(Enchantment.DAMAGE_ALL, index);
                inventory.addItem(new ItemStack[] {itemOrNull});
            }
            inventory.addItem(new ItemStack[] {new ItemStack(Material.WOOD_AXE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.GOLD_AXE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.STONE_AXE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.IRON_AXE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.DIAMOND_AXE)});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_AXE")});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_AXE")});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.BOW)});
            for (int i = 1; i < 6; i++) {
                ItemStack item = new ItemStack(Material.BOW);
                item.addEnchantment(Enchantment.ARROW_DAMAGE, i);
                inventory.addItem(new ItemStack[] {item});
            }
            inventory.addItem(new ItemStack[] {new ItemStack(Material.ARROW, 64)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.BOWL, 32)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.RED_MUSHROOM, 32)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.BROWN_MUSHROOM, 32)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.MUSHROOM_SOUP)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.GOLDEN_APPLE, 8)});
            ItemStack item = new ItemStack(Material.GOLDEN_APPLE);
            item.setDurability((short) 1);
            inventory.addItem(new ItemStack[] {item});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.COOKED_BEEF, 64)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.ENDER_PEARL, 16)});
            inventory.addItem(new ItemStack[] {
                ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, kitText("custom-kit.air"), (byte) 1)
            });
            try {
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.SPEED, 1, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.SPEED, 2, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.STRENGTH, 1, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.STRENGTH, 2, false)});
                inventory.addItem(new ItemStack[] {
                    this.createPotionItem(PotionType.FIRE_RESISTANCE, 1, false)
                });
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.REGEN, 1, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.REGEN, 2, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.JUMP, 2, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.INVISIBILITY, 1, false)});
                inventory.addItem(new ItemStack[] {this.createPotionItem(PotionType.INSTANT_HEAL, 2, false)});
                PotionType[] potionTypes = new PotionType[] {
                    PotionType.INSTANT_DAMAGE, PotionType.SLOWNESS, PotionType.POISON,
                            PotionType.WEAKNESS, PotionType.INSTANT_HEAL
                };
                for (PotionType potionType : potionTypes) {
                    inventory.addItem(new ItemStack[] {this.createPotionItem(potionType, 1, true)});
                    inventory.addItem(new ItemStack[] {this.createPotionItem(potionType, 2, true)});
                }
            } catch (Exception failure) {
                if (SPDebugger.Companion.getTRACE()) {
                    failure.printStackTrace();
                }
            }
        }
        whoClicked.openInventory(inventory);

        return false;
    }

    private boolean handleArmorSlot(InventoryClickEvent event, Player whoClicked) {
        if (!PermissionsManager.hasPermission(whoClicked, Permission.CUSTOM_KIT_ARMOR)) {
            this.plugin.sendMessage(whoClicked, "no-permission");
            return true;
        }
        if (event.getSlot() == 0) {
            Inventory inventory = Bukkit.createInventory(null, 27, kitText("custom-kit.helmets"));
            inventory.addItem(new ItemStack[] {new ItemStack(Material.LEATHER_HELMET)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.GOLD_HELMET)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.CHAINMAIL_HELMET)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.IRON_HELMET)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.DIAMOND_HELMET)});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_HELMET")});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_HELMET")});
            inventory.addItem(new ItemStack[] {
                ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, kitText("custom-kit.air"), (byte) 1)
            });
            this.populateArmorEnchantments(inventory, false);
            whoClicked.openInventory(inventory);
        } else if (event.getSlot() == 1) {
            Inventory inventory = Bukkit.createInventory(null, 27, kitText("custom-kit.chestplates"));
            inventory.addItem(new ItemStack[] {new ItemStack(Material.LEATHER_CHESTPLATE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.GOLD_CHESTPLATE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.CHAINMAIL_CHESTPLATE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.IRON_CHESTPLATE)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.DIAMOND_CHESTPLATE)});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_CHESTPLATE")});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_CHESTPLATE")});
            inventory.addItem(new ItemStack[] {
                ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, kitText("custom-kit.air"), (byte) 1)
            });
            this.populateArmorEnchantments(inventory, false);
            whoClicked.openInventory(inventory);
        } else if (event.getSlot() == 2) {
            Inventory inventory = Bukkit.createInventory(null, 27, kitText("custom-kit.leggings"));
            inventory.addItem(new ItemStack[] {new ItemStack(Material.LEATHER_LEGGINGS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.GOLD_LEGGINGS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.CHAINMAIL_LEGGINGS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.IRON_LEGGINGS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.DIAMOND_LEGGINGS)});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_LEGGINGS")});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_LEGGINGS")});
            inventory.addItem(new ItemStack[] {
                ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, kitText("custom-kit.air"), (byte) 1)
            });
            this.populateArmorEnchantments(inventory, false);
            whoClicked.openInventory(inventory);
        } else if (event.getSlot() == 3) {
            Inventory inventory = Bukkit.createInventory(null, 36, kitText("custom-kit.boots"));
            inventory.addItem(new ItemStack[] {new ItemStack(Material.LEATHER_BOOTS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.GOLD_BOOTS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.CHAINMAIL_BOOTS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.IRON_BOOTS)});
            inventory.addItem(new ItemStack[] {new ItemStack(Material.DIAMOND_BOOTS)});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("NETHERITE_BOOTS")});
            inventory.addItem(new ItemStack[] {ItemStackUtil.itemOrAir("COPPER_BOOTS")});
            inventory.addItem(new ItemStack[] {
                ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, kitText("custom-kit.air"), (byte) 1)
            });
            this.populateArmorEnchantments(inventory, true);
            whoClicked.openInventory(inventory);
        }

        return false;
    }

    private boolean handleMainMenu(InventoryClickEvent event, ItemStack clickedItem, Player whoClicked) {
        event.setCancelled(true);
        String yesText = this.plugin.translateMessageLines(whoClicked, "yes-or-true", false, null)[0];
        String noText = this.plugin.translateMessageLines(whoClicked, "no-or-false", false, null)[0];
        if (event.getSlot() == 5) {
            if (!PermissionsManager.hasPermission(whoClicked, Permission.CUSTOM_KIT_COMBO)) {
                this.plugin.sendMessage(whoClicked, "no-permission");
                return true;
            }
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            customKit.setCombo(!customKit.isCombo());
            ItemMeta meta = clickedItem.getItemMeta();
            meta.setDisplayName(kitText("custom-kit.combo").replace("<value>",
                    (customKit.isCombo() + "").replace("true", yesText).replace("false", noText)));
            clickedItem.setItemMeta(meta);
        } else if (event.getSlot() == 6) {
            if (!PermissionsManager.hasPermission(whoClicked, Permission.CUSTOM_KIT_HORSE)) {
                this.plugin.sendMessage(whoClicked, "no-permission");
                return true;
            }
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            customKit.setHorse(!customKit.isHorse());
            ItemMeta meta = clickedItem.getItemMeta();
            meta.setDisplayName(kitText("custom-kit.horse")
                    .replace("<value>", customKit.isHorse() ? yesText : noText));
            clickedItem.setItemMeta(meta);
        } else if (event.getSlot() == 7) {
            if (!PermissionsManager.hasPermission(whoClicked, Permission.CUSTOM_KIT_BUILD)) {
                this.plugin.sendMessage(whoClicked, "no-permission");
                return true;
            }
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            customKit.setBuild(!customKit.isBuild());
            ItemMeta meta = clickedItem.getItemMeta();
            meta.setDisplayName(kitText("custom-kit.build")
                    .replace("<value>", customKit.isBuild() ? yesText : noText));
            clickedItem.setItemMeta(meta);
        } else if (event.getSlot() == 8) {
            if (!PermissionsManager.hasPermission(whoClicked, Permission.CUSTOM_KIT_BOW)) {
                this.plugin.sendMessage(whoClicked, "no-permission");
                return true;
            }
            this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            customKit.setOnlyBow(!customKit.isOnlyBow());
            ItemMeta meta = clickedItem.getItemMeta();
            meta.setDisplayName(kitText("custom-kit.bow")
                    .replace("<value>", customKit.isOnlyBow() ? yesText : noText));
            clickedItem.setItemMeta(meta);
        } else if (event.getSlot() == 4) {
            openNameEditor(whoClicked);
        } else if (event.getSlot() > 17) {
            return handleItemSlot(event, clickedItem, whoClicked);
        } else {
            return handleArmorSlot(event, whoClicked);
        }

        return false;
    }

    private void handleItemSelection(InventoryClickEvent event, ItemStack clickedItem, Player whoClicked) {
        event.setCancelled(true);
        this.plugin.getPlayerKitsHandler().refreshCustomKitMeta(whoClicked);
        BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
        String customKitItem = event.getView().getTitle().replace(kitText("custom-kit.item"), "");
        if (event.getClick() != ClickType.SHIFT_LEFT && event.getClick() != ClickType.SHIFT_RIGHT) {
            try {
                int index = Integer.parseInt(customKitItem) - 1;
                if (clickedItem.getType().equals(Material.STAINED_GLASS_PANE)) {
                    customKit.getInventory().set(index, new ItemStack(Material.AIR));
                } else {
                    customKit.getInventory().set(index, clickedItem);
                }
            } catch (Exception ignored) {
            }
        } else {
            for (int index = 0; index < customKit.getInventory().size(); index++) {
                ItemStack selectedItem = customKit.getInventory().get(index);
                if (selectedItem == null || selectedItem.getType() == Material.AIR
                        || clickedItem.getType() == Material.STAINED_GLASS_PANE
                        && clickedItem.getItemMeta().hasDisplayName()) {
                    if (clickedItem.getType().equals(Material.STAINED_GLASS_PANE)
                            && clickedItem.getItemMeta().hasDisplayName()) {
                        customKit.getInventory().set(index, new ItemStack(Material.AIR));
                    } else {
                        customKit.getInventory().set(index, clickedItem);
                    }
                }
            }
        }
        this.plugin.getPlayerKitsHandler().openCustomKit(whoClicked);
    }

    private String kitText(String key) {
        return CommonUtil.translateColors(plugin.getConfiguration().getString(key));
    }
}
