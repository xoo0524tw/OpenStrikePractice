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
    private static final Lazy<Boolean> disableInventoryModLazy =
            LazyKt.lazy(
                    () ->
                            StrikePractice.getInstance()
                                    .getConfiguration()
                                    .getBoolean("disable-inventory-modifications"));

    public static final boolean isInventoryModDisabled() {
        return Companion.isInventoryModDisabled();
    }

    public static final void clearInventory(Player var0, boolean var1) {
        Companion.clearInventory(var0, var1);
    }

    public static final void setContents(Player var0, ItemStack[] var1) {
        Companion.setContents(var0, var1);
    }

    public static final void runIfModEnabled(Runnable var0) {
        Companion.runIfModEnabled(var0);
    }

    public static final void closeInventorySafe(Player var0) {
        Companion.closeInventorySafe(var0);
    }

    public static final void dropItems(Entity var0, List<ItemStack> var1, int var2) {
        Companion.dropItems(var0, var1, var2);
    }

    public static final void dropInventory(Player var0, int var1) {
        Companion.dropInventory(var0, var1);
    }

    public static final boolean hasTotem(Player var0) {
        return Companion.hasTotem(var0);
    }

    public static final void clearInventoryOnly(Player var0) {
        Companion.clearInventoryOnly(var0);
    }

    public static final class Companion {
        private Companion() {}

        private final boolean getDisableInventoryMod() {
            Lazy var1 = PlayerInventory.disableInventoryModLazy;
            Object var10000 = var1.getValue();
            return (Boolean) var10000;
        }

        public final boolean isInventoryModDisabled() {
            return this.getDisableInventoryMod();
        }

        public final void clearInventory(Player p, boolean var2) {
            if (!this.isInventoryModDisabled()) {
                p.getInventory().clear();
                if (var2) {
                    p.getInventory().setArmorContents(new ItemStack[4]);
                }
                InventoryView var10000 = p.getOpenInventory();
                if (var10000 != null) {
                    Inventory var6 = var10000.getTopInventory();
                    if (var6 != null) {
                        Inventory var3 = var6;
                        Inventory var4 = var3;
                        if (var4.getType() == InventoryType.CRAFTING) {
                            PlayerInventory.Companion.setItemSafe(var4, 0, null);
                            PlayerInventory.Companion.setItemSafe(var4, 1, null);
                            PlayerInventory.Companion.setItemSafe(var4, 2, null);
                            PlayerInventory.Companion.setItemSafe(var4, 3, null);
                            PlayerInventory.Companion.setItemSafe(var4, 4, null);
                        }
                    }
                }
                org.bukkit.inventory.PlayerInventory var10001 = p.getInventory();
                this.setItemSafe((Inventory) var10001, 40, null);
                p.setItemOnCursor(null);
            }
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

        public final void dropItems(Entity p, List<ItemStack> items, int var3) {
            ArrayList var4 = new ArrayList();
            for (ItemStack var6 : items) {
                if (ItemStackUtil.isValid(var6)) {
                    Item var7 = p.getWorld().dropItemNaturally(p.getLocation(), var6);
                    var7.setMetadata(
                            "StrikePracticeItemDrop",
                            (MetadataValue)
                                    (new FixedMetadataValue(
                                            (Plugin) StrikePractice.getInstance(), true)));
                    var4.add(var7);
                }
            }
            items.clear();
            Scheduler.runLater(() -> PlayerInventory.Companion.removeDroppedItems(var4), var3);
        }

        public final void dropInventory(Player p, int var2) {
            ArrayList var3 = new ArrayList();
            for (ItemStack var5 : p.getInventory()) {
                if (ItemStackUtil.isValid(var5)) {
                    Item var6 = p.getWorld().dropItemNaturally(p.getLocation(), var5);
                    var6.setMetadata(
                            "StrikePracticeItemDrop",
                            (MetadataValue)
                                    (new FixedMetadataValue(
                                            (Plugin) StrikePractice.getInstance(), true)));
                    var3.add(var6);
                }
            }
            Scheduler.runLater(() -> PlayerInventory.Companion.runIfModEnabled(var3), var2);
        }

        private final void setItemSafe(Inventory var1, int var2, ItemStack var3) {
            try {
                var1.setItem(var2, var3);
            } catch (Exception var5) {
                SPDebugger.Companion.debug("Failed to set item in slot " + var2 + ": " + var3);
                if (SPDebugger.Companion.getTRACE()) {
                    var5.printStackTrace();
                }
            }
        }

        public final void closeInventorySafe(HumanEntity var1) {
            Scheduler.runSync(() -> PlayerInventory.Companion.closeInventory(var1));
        }

        public final boolean hasTotem(Player p) {
            if (!StrikePractice.getInstance().getNMSProvider().isOver188) {
                return false;
            } else {
                return this.isTotem(p.getItemInHand())
                        ? true
                        : this.isTotem(
                                StrikePractice.getInstance()
                                        .getNMSProvider()
                                        .getAccess()
                                        .getItemInOffHand(p));
            }
        }

        private final boolean isTotem(ItemStack var1) {
            return var1 != null
                    && var1.getType() != null
                    && StringsKt.contains(var1.getType().toString(), "TOTEM", false);
        }

        public final void clearInventoryOnly(Player p) {
            this.clearInventory(p, false);
        }

        private static final void removeDroppedItems(ArrayList $entities) {
            for (Item var2 : (Iterable<Item>) ($entities)) {
                var2.remove();
            }
            $entities.clear();
        }

        private static final void runIfModEnabled(ArrayList $entities) {
            for (Item var2 : (Iterable<Item>) ($entities)) {
                var2.remove();
            }
            $entities.clear();
        }

        private static final void closeInventory(HumanEntity $this_closeInventorySafe) {
            $this_closeInventorySafe.closeInventory();
        }
    }
}
