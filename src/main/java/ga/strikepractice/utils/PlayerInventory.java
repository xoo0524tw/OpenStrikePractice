package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.text.StringsKt;

import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

public final class PlayerInventory {
    public static final PlayerInventory.Companion Companion = new PlayerInventory.Companion();
    private static final Lazy<Boolean> disableInventoryModLazy = LazyKt.lazy(() ->
            StrikePractice.getInstance().getConfiguration().getBoolean("disable-inventory-modifications"));

    public static final boolean isInventoryModDisabled() {
        return Companion.isInventoryModDisabled();
    }

    public static final void clearInventory(Player player, boolean clearArmor) {
        Companion.clearInventory(player, clearArmor);
    }

    public static final void setContents(Player player, ItemStack[] items) {
        Companion.setContents(player, items);
    }

    public static final void runIfModEnabled(Runnable runnable) {
        Companion.runIfModEnabled(runnable);
    }

    public static final void closeInventorySafe(Player player) {
        Companion.closeInventorySafe(player);
    }

    public static final void dropItems(Entity entity, List<ItemStack> items, int pickupDelay) {
        Companion.dropItems(entity, items, pickupDelay);
    }

    public static final void dropInventory(Player player, int pickupDelay) {
        Companion.dropInventory(player, pickupDelay);
    }

    public static final boolean hasTotem(Player player) {
        return Companion.hasTotem(player);
    }

    public static final void clearInventoryOnly(Player player) {
        Companion.clearInventoryOnly(player);
    }

    public static final class Companion {
        private Companion() {}

        private final boolean getDisableInventoryMod() {
            Lazy disableInventoryModLazy = PlayerInventory.disableInventoryModLazy;
            Object entryValue = disableInventoryModLazy.getValue();
            return (Boolean) entryValue;
        }

        public final boolean isInventoryModDisabled() {
            return this.getDisableInventoryMod();
        }

        public final void clearInventory(Player p, boolean clearArmor) {
            if (this.isInventoryModDisabled()) {
                return;
            }

            p.getInventory().clear();
            if (clearArmor) {
                p.getInventory().setArmorContents(new ItemStack[4]);
            }
            InventoryView inventoryView = p.getOpenInventory();
            if (inventoryView != null) {
                Inventory topInventory = inventoryView.getTopInventory();
                if (topInventory != null) {
                    Inventory inventory = topInventory;
                    Inventory playerInventory = inventory;
                    if (playerInventory.getType() == InventoryType.CRAFTING) {
                        PlayerInventory.Companion.setItemSafe(playerInventory, 0, null);
                        PlayerInventory.Companion.setItemSafe(playerInventory, 1, null);
                        PlayerInventory.Companion.setItemSafe(playerInventory, 2, null);
                        PlayerInventory.Companion.setItemSafe(playerInventory, 3, null);
                        PlayerInventory.Companion.setItemSafe(playerInventory, 4, null);
                    }
                }
            }
            org.bukkit.inventory.PlayerInventory inventory = p.getInventory();
            this.setItemSafe((Inventory) inventory, 40, null);
            p.setItemOnCursor(null);
        }

        public final void setContents(Player p, ItemStack[] contents) {
            if (!this.isInventoryModDisabled()) {
                p.getInventory().setContents(contents);
            }
        }

        public final void runIfModEnabled(Runnable runnable) {
            if (!this.isInventoryModDisabled()) {
                runnable.run();
            }
        }

        public final void closeInventorySafe(Player p) {
            this.closeInventorySafe((HumanEntity) p);
        }

        public final void dropItems(Entity p, List<ItemStack> items, int pickupDelay) {
            ArrayList droppedItems = new ArrayList();
            for (ItemStack item : items) {
                if (ItemStackUtil.isValid(item)) {
                    Item otherItem = p.getWorld().dropItemNaturally(p.getLocation(), item);
                    otherItem.setMetadata("StrikePracticeItemDrop",
                            (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), true)));
                    droppedItems.add(otherItem);
                }
            }
            items.clear();
            Scheduler.runLater(() -> PlayerInventory.Companion.removeDroppedItems(droppedItems), pickupDelay);
        }

        public final void dropInventory(Player p, int pickupDelay) {
            ArrayList items = new ArrayList();
            for (ItemStack item : p.getInventory()) {
                if (ItemStackUtil.isValid(item)) {
                    Item otherItem = p.getWorld().dropItemNaturally(p.getLocation(), item);
                    otherItem.setMetadata("StrikePracticeItemDrop",
                            (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), true)));
                    items.add(otherItem);
                }
            }
            Scheduler.runLater(() -> PlayerInventory.Companion.runIfModEnabled(items), pickupDelay);
        }

        private final void setItemSafe(Inventory inventory, int slot, ItemStack item) {
            try {
                inventory.setItem(slot, item);
            } catch (Exception failure) {
                SPDebugger.Companion.debug("Failed to set item in slot " + slot + ": " + item);
                if (SPDebugger.Companion.getTRACE()) {
                    failure.printStackTrace();
                }
            }
        }

        public final void closeInventorySafe(HumanEntity humanEntity) {
            Scheduler.runSync(() -> PlayerInventory.Companion.closeInventory(humanEntity));
        }

        public final boolean hasTotem(Player p) {
            if (!StrikePractice.getInstance().getNMSProvider().isOver188) {
                return false;
            }
            return this.isTotem(p.getItemInHand()) ? true : this.isTotem(StrikePractice.getInstance()
                    .getNMSProvider().getAccess().getItemInOffHand(p));
        }

        private final boolean isTotem(ItemStack item) {
            return item != null && item.getType() != null
                    && StringsKt.contains(item.getType().toString(), "TOTEM", false);
        }

        public final void clearInventoryOnly(Player p) {
            this.clearInventory(p, false);
        }

        private static final void removeDroppedItems(ArrayList $entities) {
            for (Item item : (Iterable<Item>) ($entities)) {
                item.remove();
            }
            $entities.clear();
        }

        private static final void runIfModEnabled(ArrayList $entities) {
            for (Item item : (Iterable<Item>) ($entities)) {
                item.remove();
            }
            $entities.clear();
        }

        private static final void closeInventory(HumanEntity $this_closeInventorySafe) {
            $this_closeInventorySafe.closeInventory();
        }
    }
}
