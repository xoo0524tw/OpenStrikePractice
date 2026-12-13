package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import kotlin.Lazy;
import kotlin.LazyKt;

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

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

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
            Lazy<?> disableInventoryModLazy = PlayerInventory.disableInventoryModLazy;
            Object cachedSetting = disableInventoryModLazy.getValue();
            return (Boolean) cachedSetting;
        }

        public final boolean isInventoryModDisabled() {
            return this.getDisableInventoryMod();
        }

        public final void clearInventory(Player player, boolean clearArmor) {
            checkNotNullParameter(player, "p");
            if (this.isInventoryModDisabled()) {
                return;
            }

            player.getInventory().clear();
            if (clearArmor) {
                player.getInventory().setArmorContents(new ItemStack[4]);
            }
            InventoryView inventoryView = player.getOpenInventory();
            if (inventoryView != null) {
                Inventory topInventory = inventoryView.getTopInventory();
                if (topInventory != null) {
                    if (topInventory.getType() == InventoryType.CRAFTING) {
                        PlayerInventory.Companion.setItemSafe(topInventory, 0, null);
                        PlayerInventory.Companion.setItemSafe(topInventory, 1, null);
                        PlayerInventory.Companion.setItemSafe(topInventory, 2, null);
                        PlayerInventory.Companion.setItemSafe(topInventory, 3, null);
                        PlayerInventory.Companion.setItemSafe(topInventory, 4, null);
                    }
                }
            }
            org.bukkit.inventory.PlayerInventory inventory = player.getInventory();
            this.setItemSafe((Inventory) inventory, 40, null);
            player.setItemOnCursor(null);
        }

        public final void setContents(Player player, ItemStack[] contents) {
            checkNotNullParameter(player, "p");
            checkNotNullParameter(contents, "contents");
            if (!this.isInventoryModDisabled()) {
                player.getInventory().setContents(contents);
            }
        }

        public final void runIfModEnabled(Runnable runnable) {
            checkNotNullParameter(runnable, "runnable");
            if (!this.isInventoryModDisabled()) {
                runnable.run();
            }
        }

        public final void closeInventorySafe(Player player) {
            checkNotNullParameter(player, "p");
            this.closeInventorySafe((HumanEntity) player);
        }

        public final void dropItems(Entity entity, List<ItemStack> items, int pickupDelay) {
            checkNotNullParameter(entity, "p");
            checkNotNullParameter(items, "items");
            ArrayList<Item> droppedItems = new ArrayList<>();
            for (ItemStack item : items) {
                if (ItemStackUtil.isValid(item)) {
                    Item droppedItem = entity.getWorld().dropItemNaturally(entity.getLocation(), item);
                    droppedItem.setMetadata("StrikePracticeItemDrop",
                            (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), true)));
                    droppedItems.add(droppedItem);
                }
            }
            items.clear();
            Scheduler.runLater(() -> PlayerInventory.Companion.removeDroppedItems(droppedItems), pickupDelay);
        }

        public final void dropInventory(Player player, int pickupDelay) {
            checkNotNullParameter(player, "p");
            ArrayList<Item> items = new ArrayList<>();
            for (ItemStack item : player.getInventory()) {
                if (ItemStackUtil.isValid(item)) {
                    Item droppedItem = player.getWorld().dropItemNaturally(player.getLocation(), item);
                    droppedItem.setMetadata("StrikePracticeItemDrop",
                            (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), true)));
                    items.add(droppedItem);
                }
            }
            Scheduler.runLater(() -> PlayerInventory.Companion.removeDroppedItems(items), pickupDelay);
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
            checkNotNullParameter(humanEntity, "<this>");
            Scheduler.runSync(() -> PlayerInventory.Companion.closeInventory(humanEntity));
        }

        public final boolean hasTotem(Player player) {
            checkNotNullParameter(player, "p");
            if (!StrikePractice.getInstance().getNMSProvider().isOver188) {
                return false;
            }
            return this.isTotem(player.getItemInHand()) ? true : this.isTotem(StrikePractice.getInstance()
                    .getNMSProvider().getAccess().getItemInOffHand(player));
        }

        private final boolean isTotem(ItemStack item) {
            return item != null && item.getType() != null
                    && item.getType().toString().contains("TOTEM");
        }

        public final void clearInventoryOnly(Player player) {
            checkNotNullParameter(player, "p");
            this.clearInventory(player, false);
        }

        private static final void removeDroppedItems(ArrayList<Item> droppedItems) {
            checkNotNullParameter(droppedItems, "$entities");
            for (Item item : droppedItems) {
                item.remove();
            }
            droppedItems.clear();
        }

        private static final void closeInventory(HumanEntity viewer) {
            checkNotNullParameter(viewer, "$this_closeInventorySafe");
            viewer.closeInventory();
        }
    }
}
